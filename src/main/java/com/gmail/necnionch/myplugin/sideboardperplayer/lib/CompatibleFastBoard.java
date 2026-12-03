package com.gmail.necnionch.myplugin.sideboardperplayer.lib;

import com.viaversion.viaversion.api.Via;
import com.viaversion.viaversion.api.protocol.version.ProtocolVersion;
import fr.mrmicky.fastboard.adventure.FastBoard;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

public class CompatibleFastBoard extends FastBoard {

    private static final boolean HAS_VIA = hasVia();

    private static boolean hasVia() {
        try {
            Class.forName("com.viaversion.viaversion.api.Via");
            Class.forName("com.viaversion.viaversion.api.protocol.version.ProtocolVersion");
        } catch (ClassNotFoundException e) {
            return false;
        }
        return true;
    }

    public CompatibleFastBoard(Player player) {
        super(player);
    }

    @Override
    protected boolean hasCustomScores() {
        if (HAS_VIA && Bukkit.getServer().getPluginManager().isPluginEnabled("ViaVersion")) {
            return Via.getAPI().getPlayerVersion(getPlayer()) >= ProtocolVersion.v1_20_3.getVersion();
        }
        return super.hasCustomScores();
    }

}