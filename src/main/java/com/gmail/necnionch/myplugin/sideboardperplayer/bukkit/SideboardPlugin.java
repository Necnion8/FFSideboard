package com.gmail.necnionch.myplugin.sideboardperplayer.bukkit;

import com.comphenix.protocol.PacketType;
import com.comphenix.protocol.ProtocolLibrary;
import com.comphenix.protocol.events.PacketAdapter;
import com.comphenix.protocol.events.PacketEvent;
import com.gmail.necnionch.myplugin.sideboardperplayer.bukkit.commands.SideboardCommand;
import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.viaversion.viaversion.ViaAPIBase;
import com.viaversion.viaversion.ViaVersionPlugin;
import com.viaversion.viaversion.api.ViaAPI;
import com.viaversion.viaversion.bukkit.platform.BukkitViaAPI;
import dev.jorel.commandapi.CommandAPI;
import dev.jorel.commandapi.CommandAPIHandler;
import net.md_5.bungee.api.ChatColor;
import net.md_5.bungee.api.chat.BaseComponent;
import net.md_5.bungee.api.chat.ComponentBuilder;
import net.minecraft.commands.CommandListenerWrapper;
import net.minecraft.commands.arguments.ArgumentChatComponent;
import net.minecraft.network.chat.ChatComponentUtils;
import net.minecraft.network.chat.ChatModifier;
import net.minecraft.network.chat.IChatBaseComponent;
import net.minecraft.network.chat.IChatMutableComponent;
import net.minecraft.network.chat.contents.LiteralContents;
import net.minecraft.server.level.WorldServer;
import net.minecraft.world.phys.Vec2F;
import net.minecraft.world.phys.Vec3D;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.block.Block;
import org.bukkit.command.BlockCommandSender;
import org.bukkit.command.CommandSender;
import org.bukkit.craftbukkit.v1_19_R1.CraftServer;
import org.bukkit.craftbukkit.v1_19_R1.CraftWorld;
import org.bukkit.craftbukkit.v1_19_R1.entity.CraftEntity;
import org.bukkit.craftbukkit.v1_19_R1.entity.CraftPlayer;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scoreboard.Scoreboard;
import org.jetbrains.annotations.NotNull;

import java.awt.*;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;


public class SideboardPlugin extends JavaPlugin implements Listener {
    private static SideboardPlugin instance;
    private SideboardManager manager;
    private static ViaAPI<Player> viaAPI;
    private static final Map<Integer, ChatColor> colorCodeMap = Stream.of(ChatColor.values())
            .filter(cc -> Objects.nonNull(cc.getColor()))
            .collect(Collectors.toMap(cc -> (cc.getColor().getRed() & 0xFF) << 16 | ((cc.getColor().getGreen() & 0xFF) << 8) | ((cc.getColor().getBlue() & 0xFF)), cc -> cc));


    @Override
    public void onLoad() {
        instance = this;
        manager = new SideboardManager();
        new SideboardCommand(this, manager).register(this);
    }

    @Override
    public void onEnable() {
        try {
            CraftPlayer.class.getSimpleName();
        } catch (Throwable e) {
            getLogger().severe("Unsupported Server version! (1.19.2 only)");
            setEnabled(false);
            return;
        }

        getServer().getPluginManager().registerEvents(this, this);
        getServer().getScheduler().scheduleSyncRepeatingTask(this, manager, 0, 1);

        if (getServer().getPluginManager().isPluginEnabled("ViaVersion")) {
            getLogger().info("Hooked to ViaVersion");
            viaAPI = ViaVersionPlugin.getInstance().getApi();
        }

        // by ProtocolLib
        PacketType[] types = {
                PacketType.Play.Server.SCOREBOARD_DISPLAY_OBJECTIVE,
                PacketType.Play.Server.SCOREBOARD_OBJECTIVE,
                PacketType.Play.Server.SCOREBOARD_SCORE,
                PacketType.Play.Server.SCOREBOARD_TEAM
        };
        ProtocolLibrary.getProtocolManager().addPacketListener(new PacketAdapter(this, types) {
            @Override
            public void onPacketReceiving(PacketEvent event) {
                super.onPacketReceiving(event);
            }

            @Override
            public void onPacketSending(PacketEvent event) {
                if (!PlayerBoard.HANDLE_PLAYERS.contains(event.getPlayer()))
                    return;

                if (!Boolean.TRUE.equals(event.getPacket().getMeta("sideboardHandling").orElse(false))) {
                    event.setCancelled(true);
                }
            }
        });
    }

    @Override
    public void onDisable() {
        viaAPI = null;
        manager.unregister();
        CommandAPI.unregister("sideboard", true);
    }


    public static SideboardPlugin getInstance() {
        return instance;
    }

    public static OptionalInt getPlayerVersion(Player player) {
        if (viaAPI != null)
            return OptionalInt.of(viaAPI.getPlayerVersion(player));
        return OptionalInt.empty();
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        Set<Scoreboard> scoreboards = Bukkit.getOnlinePlayers().stream()
                .filter(p -> !p.equals(event.getPlayer()))
                .map(Player::getScoreboard)
                .collect(Collectors.toSet());

        for (CustomBoard board : CustomBoard.getBoards()) {
            if (!scoreboards.contains(board.getScoreboard())) {
                CustomBoard.removeBoard(board);
            }
        }

        manager.removePlayerBoard(event.getPlayer());
    }



    public static String convertJsonToString(@NotNull CommandSender sender, @NotNull Entity target, @NotNull String json) throws CommandSyntaxException {
        IChatBaseComponent chatComponent = ArgumentChatComponent.a().parse(new StringReader(json));
        Location loc = target.getLocation();

        CommandListenerWrapper wrapper = new CommandListenerWrapper(
                getListener(sender).c,
                new Vec3D(loc.getX(), loc.getY(), loc.getZ()),
                new Vec2F(loc.getYaw(), loc.getPitch()),
                ((CraftWorld) target.getWorld()).getHandle(),
                0,  // permission level?
                target.getName(),
                chatComponent,
                ((CraftServer) Bukkit.getServer()).getServer(),
                ((CraftEntity) target).getHandle()
        );

        net.minecraft.world.entity.Entity entity = null;
        if (sender instanceof Player) {
            entity = ((CraftPlayer) sender).getHandle();
        } else if (sender instanceof Entity) {
            entity = ((CraftEntity) sender).getHandle();
        }

        IChatMutableComponent components = ChatComponentUtils.a(wrapper, chatComponent, entity, 0);

        return BaseComponent.toLegacyText(getBaseComponentsFromChatComponent(components));
    }

    public static String convertJsonToString(@NotNull CommandSender sender, @NotNull String json) throws CommandSyntaxException {
        if (sender instanceof Entity)  // bypass selector permission
            return convertJsonToString(Bukkit.getConsoleSender(), ((Entity) sender), json);

        IChatBaseComponent chatComponent = ArgumentChatComponent.a().parse(new StringReader(json));
        Vec3D loc;
        Vec2F look;
        WorldServer world;

        if (sender instanceof BlockCommandSender) {
            Block block = ((BlockCommandSender) sender).getBlock();
            Location loc2 = block.getLocation();
            loc = new Vec3D(loc2.getX(), loc2.getY(), loc2.getZ());
            look = new Vec2F(loc2.getYaw(), loc2.getPitch());
            world = ((CraftWorld) block.getWorld()).getHandle();
        } else {
            loc = new Vec3D(0, 0, 0);
            look = new Vec2F(0, 0);
            world = ((CraftWorld) Bukkit.getServer().getWorlds().get(0)).getHandle();
        }

        CommandListenerWrapper wrapper = new CommandListenerWrapper(
                getListener(sender).c, loc, look, world, 0,  // permission level?
                sender.getName(),
                chatComponent,
                ((CraftServer) Bukkit.getServer()).getServer(),
                null
        );

        IChatBaseComponent components = ChatComponentUtils.a(wrapper, chatComponent, null, 0);

        return BaseComponent.toLegacyText(getBaseComponentsFromChatComponent(components));
    }

    public static BaseComponent[] convertJsonToComponents(@NotNull CommandSender sender, @NotNull Entity target, @NotNull String json) throws CommandSyntaxException {
        IChatBaseComponent chatComponent = ArgumentChatComponent.a().parse(new StringReader(json));
        Location loc = target.getLocation();

        CommandListenerWrapper wrapper = new CommandListenerWrapper(
                getListener(sender).c,
                new Vec3D(loc.getX(), loc.getY(), loc.getZ()),
                new Vec2F(loc.getYaw(), loc.getPitch()),
                ((CraftWorld) target.getWorld()).getHandle(),
                0,  // permission level?
                target.getName(),
                chatComponent,
                ((CraftServer) Bukkit.getServer()).getServer(),
                ((CraftEntity) target).getHandle()
        );

        net.minecraft.world.entity.Entity entity = null;
        if (sender instanceof Player) {
            entity = ((CraftPlayer) sender).getHandle();
        } else if (sender instanceof Entity) {
            entity = ((CraftEntity) sender).getHandle();
        }

        IChatMutableComponent components = ChatComponentUtils.a(wrapper, chatComponent, entity, 0);

        return getBaseComponentsFromChatComponent(components);
    }

    public static BaseComponent[] convertJsonToComponents(@NotNull CommandSender sender, @NotNull String json) throws CommandSyntaxException {
        IChatBaseComponent chatComponent = ArgumentChatComponent.a().parse(new StringReader(json));
        Vec3D loc;
        Vec2F look;
        WorldServer world;

        if (sender instanceof Entity) {
            Location loc2 = ((Entity) sender).getLocation();
            loc = new Vec3D(loc2.getX(), loc2.getY(), loc2.getZ());
            look = new Vec2F(loc2.getYaw(), loc2.getPitch());
            world = ((CraftWorld) ((Entity) sender).getWorld()).getHandle();

        } else if (sender instanceof BlockCommandSender) {
            Block block = ((BlockCommandSender) sender).getBlock();
            Location loc2 = block.getLocation();
            loc = new Vec3D(loc2.getX(), loc2.getY(), loc2.getZ());
            look = new Vec2F(loc2.getYaw(), loc2.getPitch());
            world = ((CraftWorld) block.getWorld()).getHandle();
        } else {
            loc = new Vec3D(0, 0, 0);
            look = new Vec2F(0, 0);
            world = ((CraftWorld) Bukkit.getServer().getWorlds().get(0)).getHandle();
        }

        CommandListenerWrapper wrapper = new CommandListenerWrapper(
                getListener(sender).c, loc, look, world, 0,  // permission level?
                sender.getName(),
                chatComponent,
                ((CraftServer) Bukkit.getServer()).getServer(),
                (sender instanceof Entity) ? ((CraftEntity) sender).getHandle() : null
        );

        net.minecraft.world.entity.Entity entity = null;
        if (sender instanceof Player) {
            entity = ((CraftPlayer) sender).getHandle();
        } else if (sender instanceof Entity) {
            entity = ((CraftEntity) sender).getHandle();
        }

        IChatBaseComponent components = ChatComponentUtils.a(wrapper, chatComponent, entity, 0);

        return getBaseComponentsFromChatComponent(components);
    }


    public static CommandListenerWrapper getListener(CommandSender sender) {
        return ((CommandListenerWrapper) CommandAPIHandler.getInstance().getNMS().getCLWFromCommandSender(sender));
//        if (sender instanceof Player) {
//            return ((CraftPlayer) sender).getHandle();
//        }
//        if (sender instanceof BlockCommandSender) {
//            return ((CraftBlockCommandSender) sender).getWrapper();
//        }
//        if (sender instanceof CommandMinecart) {
//            return ((CraftMinecartCommand) sender).getHandle().getCommandBlock().getWrapper();
//        }
//        if (sender instanceof RemoteConsoleCommandSender) {
//            return ((DedicatedServer) MinecraftServer.getServer()).remoteControlCommandListener.getWrapper();
//        }
//        if (sender instanceof ConsoleCommandSender) {
//            return ((CraftServer) sender.getServer()).getServer().getServerCommandListener();
//        }
//        if (sender instanceof ProxiedCommandSender) {
//            return ((ProxiedNativeCommandSender) sender).getHandle();
//        }
//
//        throw new IllegalArgumentException("Cannot make " + sender + " a vanilla command listener");
    }


    public static BaseComponent[] getBaseComponentsFromChatComponent(IChatBaseComponent base) {
        ComponentBuilder b = new ComponentBuilder();

        ChatModifier defaultModifier;
        if (base.b() instanceof LiteralContents) {
            b.append(((LiteralContents) base.b()).a());
            applyChatModifier(b, base.a());
            defaultModifier = base.a();
        } else {
            defaultModifier = ChatModifier.a;
        }

        for (IChatBaseComponent component : base.c()) {
            b.append(component.getString(), ComponentBuilder.FormatRetention.NONE);
            if (component.a().toString().equals("{}")) {  // unset
                applyChatModifier(b, defaultModifier);
            } else {
                applyChatModifier(b, component.a());
            }
        }
        return b.create();
    }

    public static void applyChatModifier(ComponentBuilder builder, ChatModifier modifier) {
        Optional.ofNullable(modifier.a()).ifPresent(color ->
                builder.color(Optional.ofNullable(colorCodeMap.get(color.a()))
                        .orElseGet(() -> ChatColor.of(new Color(color.a()))))
        );

        if (modifier.b())
            builder.bold(true);
        if (modifier.c())
            builder.italic(true);
        if (modifier.d())
            builder.underlined(true);
        if (modifier.e())
            builder.strikethrough(true);
        if (modifier.f())
            builder.obfuscated(true);
    }

}
