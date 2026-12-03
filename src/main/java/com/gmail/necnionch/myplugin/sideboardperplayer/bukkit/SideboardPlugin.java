package com.gmail.necnionch.myplugin.sideboardperplayer.bukkit;

import com.gmail.necnionch.myplugin.functionforge.bukkit.util.FFUtil;
import com.gmail.necnionch.myplugin.sideboardperplayer.bukkit.packet.PacketListener;
import com.google.gson.JsonSyntaxException;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.entity.Entity;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.util.logging.Level;


public class SideboardPlugin extends JavaPlugin implements Listener {
    private static SideboardPlugin instance;
    private final SideboardManager manager;
    private PacketListener packetListener;

    public SideboardPlugin(SideboardManager manager) {
        this.manager = manager;
    }

    @Override
    public void onLoad() {
        instance = this;
    }

    @Override
    public void onEnable() {
        getServer().getPluginManager().registerEvents(this, this);
        getServer().getScheduler().scheduleSyncRepeatingTask(this, manager, 0, 1);
        if (packetListener == null) {
            packetListener = new PacketListener(this);
            packetListener.register();
        }
    }

    @Override
    public void onDisable() {
        manager.unregister();
        if (packetListener != null) {
            packetListener.unregister();
            packetListener = null;
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        manager.removePlayerBoard(event.getPlayer());
    }


    public static SideboardPlugin getInstance() {
        return instance;
    }

    public static Component convertJsonToString(@Nullable Entity target, @NotNull String json) throws IllegalArgumentException {
        try {
            return FFUtil.deserializeComponentJson(json, target);
        } catch (JsonSyntaxException | IOException e) {
            instance.getLogger().warning("Failed to parsing tellraw json: ");
            instance.getLogger().warning("  message: " + e.getMessage());
            instance.getLogger().warning("  json   : " + json);
            instance.getLogger().log(Level.WARNING, "Exception trace:", e);
            return Component.text("JSON Error", NamedTextColor.DARK_RED);
        }
    }

}
