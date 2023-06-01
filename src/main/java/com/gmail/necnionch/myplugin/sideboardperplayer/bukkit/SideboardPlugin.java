package com.gmail.necnionch.myplugin.sideboardperplayer.bukkit;

import com.gmail.necnionch.myplugin.commandextensionlib.bukkit.CommandExtensionLib;
import com.gmail.necnionch.myplugin.sideboardperplayer.bukkit.commands.ICommand;
import com.gmail.necnionch.myplugin.sideboardperplayer.bukkit.commands.SideboardCommand;
import dev.jorel.commandapi.CommandAPI;
import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scoreboard.Scoreboard;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.lang.reflect.Constructor;
import java.util.Set;
import java.util.stream.Collectors;


public class SideboardPlugin extends JavaPlugin implements Listener {
    private static SideboardPlugin instance;
    private SideboardManager manager;

    @Override
    public void onLoad() {
        instance = this;
        manager = new SideboardManager();

        if (SideboardCommand.testAPI()) {
            // new api
            new SideboardCommand(this, manager).register(this);

        } else {
            // legacy
            try {
                Class<?> legacyClass = Class.forName(SideboardCommand.class.getPackage().getName() + "." + "SideboardCommandLegacy");
                Constructor<?> constructor = legacyClass.getConstructor(SideboardPlugin.class, SideboardManager.class);
                ((ICommand) constructor.newInstance(this, manager)).register(this);

            } catch (ReflectiveOperationException e) {
                e.printStackTrace();
                getLogger().warning("Failed to register command (legacy api)");
            }
        }
    }

    @Override
    public void onEnable() {
        getServer().getPluginManager().registerEvents(this, this);
        getServer().getScheduler().scheduleSyncRepeatingTask(this, manager, 0, 1);
    }

    @Override
    public void onDisable() {
        manager.unregister();
        CommandAPI.unregister("sideboard", true);
    }


    public static SideboardPlugin getInstance() {
        return instance;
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


    public static String convertJsonToString(@NotNull CommandSender sender, @Nullable Entity target, @NotNull String json) throws IllegalArgumentException {
        try {
            return CommandExtensionLib.getAPI().parseTellrawJson(sender, target, json);
        } catch (IllegalArgumentException e) {
            instance.getLogger().warning("Failed to parsing tellraw json: ");
            instance.getLogger().warning("  message: " + e.getMessage());
            instance.getLogger().warning("  json   : " + json);
            e.printStackTrace();
            return ChatColor.DARK_RED + "parsing error";
        }
    }

    public static String convertJsonToString(@Nullable Entity target, @NotNull String json) throws IllegalArgumentException {
        try {
            return CommandExtensionLib.getAPI().parseTellrawJson(target, json);
        } catch (IllegalArgumentException e) {
            instance.getLogger().warning("Failed to parsing tellraw json: ");
            instance.getLogger().warning("  message: " + e.getMessage());
            instance.getLogger().warning("  json   : " + json);
            e.printStackTrace();
            return ChatColor.DARK_RED + "parsing error";
        }
    }


}
