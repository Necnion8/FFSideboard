package com.gmail.necnionch.myplugin.sideboardperplayer.bukkit.packet;

import com.comphenix.protocol.PacketType;
import com.comphenix.protocol.ProtocolLibrary;
import com.comphenix.protocol.events.PacketAdapter;
import com.comphenix.protocol.events.PacketEvent;
import com.gmail.necnionch.myplugin.sideboardperplayer.bukkit.Sideboard;
import org.bukkit.plugin.Plugin;

public class PacketListener {

    private final Plugin plugin;
    private final PacketAdapter listener;

    public PacketListener(Plugin plugin) {
        this.plugin = plugin;
        this.listener = new PacketAdapter(plugin, PacketType.Play.Server.SCOREBOARD_DISPLAY_OBJECTIVE) {
            @Override
            public void onPacketSending(PacketEvent event) {
                if (Sideboard.isShown(event.getPlayer()))
                    event.setCancelled(true);
            }
        };
    }

    public void register() {
        ProtocolLibrary.getProtocolManager().addPacketListener(listener);
    }

    public void unregister() {
        ProtocolLibrary.getProtocolManager().removePacketListeners(plugin);
    }

}
