package com.gmail.necnionch.myplugin.sideboardperplayer.bukkit;

import com.comphenix.packetwrapper.WrapperPlayServerScoreboardDisplayObjective;
import com.comphenix.packetwrapper.WrapperPlayServerScoreboardObjective;
import com.comphenix.packetwrapper.WrapperPlayServerScoreboardScore;
import com.comphenix.packetwrapper.WrapperPlayServerScoreboardTeam;
import com.comphenix.protocol.PacketType;
import com.comphenix.protocol.ProtocolLibrary;
import com.comphenix.protocol.events.PacketContainer;
import com.comphenix.protocol.wrappers.EnumWrappers;
import com.comphenix.protocol.wrappers.WrappedChatComponent;
import com.google.common.collect.Lists;
import com.google.common.collect.Sets;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import org.bukkit.ChatColor;
import org.bukkit.entity.Player;
import org.bukkit.scoreboard.DisplaySlot;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.*;

public class PlayerBoard {
    public static final Set<Player> HANDLE_PLAYERS = Sets.newHashSet();

    private final Player player;
    private final Sideboard sideboard;
    private @Nullable String cachedTitle;
    private final String[] cachedLines = new String[15];
    private final String objectiveName = "%sideboard%";
    private final int lineLimit;


    public PlayerBoard(Sideboard sideboard, Player player) {
        this.player = player;
        this.sideboard = sideboard;

        OptionalInt ver = SideboardPlugin.getPlayerVersion(player);
        if (ver.isPresent()) {
            this.lineLimit = ver.getAsInt() > 340 ? -1 : 16;  // mc1.12 limit
        } else {
            this.lineLimit = -1;
        }
    }


    public Player getPlayer() {
        return player;
    }


    public void hook() {
//        SideboardPlugin.getInstance().getLogger().info("hook");
//        player.setScoreboard(scoreboard);

        WrappedChatComponent emptyComponent = WrappedChatComponent.fromText("");
        sendPacketAddObjective(emptyComponent);
        sendPacketSetSidebarSlot();
        for (int idx = 0; idx < cachedLines.length; idx++) {
            String name = String.valueOf(ChatColor.values()[idx]);
            sendPacketAddTeam(name, emptyComponent, emptyComponent, Lists.newArrayList(name));
        }
        HANDLE_PLAYERS.add(player);

    }

    public void unhook() {
////        SideboardPlugin.getInstance().getLogger().info("unhook");
//        scoreboard.clearSlot(DisplaySlot.SIDEBAR);
//        player.setScoreboard(Bukkit.getScoreboardManager().getMainScoreboard());
//        objective.unregister();
//        scoreboard.getTeams().forEach(Team::unregister);
//        scoreboard.getEntries().forEach(scoreboard::resetScores);
        for (int idx = 0; idx < cachedLines.length; idx++) {
            String name = String.valueOf(ChatColor.values()[idx]);
            sendPacketRemoveTeam(name);
        }
        sendPacketRemoveObjective();
        HANDLE_PLAYERS.remove(player);

        // restore
        player.getScoreboard().getObjectives().stream()
                .filter(obj -> DisplaySlot.SIDEBAR.equals(obj.getDisplaySlot()))
                .forEach(obj -> obj.setDisplaySlot(DisplaySlot.SIDEBAR));
    }

    public void tick() {
        refreshBoard();
    }

    private void refreshBoard() {
//        String[] split;
//        for (int idx = 0; idx < scores.length; idx++) {
//            if (idx < lines.length) {
//                split = split(convertJsonToString(player, lines[idx]));
//
//                scores[idx].setScore(idx + 1);
//                teams[idx].setPrefix(split[0]);
//                teams[idx].setSuffix(split[1]);
//
//            } else if (scores[idx].isScoreSet()) {
//                scoreboard.resetScores(scores[idx].getEntry());
//            }
//        }
        String title = convertJsonToString(player, sideboard.getTitleJson());
        if (cachedTitle == null || !cachedTitle.equals(title)) {
            sendPacketUpdateObjective(WrappedChatComponent.fromLegacyText(title));
            cachedTitle = title;
        }

        String[] lines = sideboard.getLinesJson();
        String[] split;
        String name;

        for (int idx = cachedLines.length-1; 0 <= idx; idx--) {
            name = String.valueOf(ChatColor.values()[idx]);

            if (idx < lines.length) {
                String formatted = convertJsonToString(player, lines[idx]);
                split = split(formatted);

                if (cachedLines[idx] == null) {
                    sendPacketUpdateTeam(
                            name,
                            WrappedChatComponent.fromLegacyText(split[0]),
                            WrappedChatComponent.fromLegacyText(split[1])
                    );
                    sendPacketUpdateScore(name, idx + 1);
                    cachedLines[idx] = formatted;

                } else if (!cachedLines[idx].equals(formatted)) {
                    sendPacketUpdateTeam(
                            name,
                            WrappedChatComponent.fromLegacyText(split[0]),
                            WrappedChatComponent.fromLegacyText(split[1])
                    );
                    cachedLines[idx] = formatted;
                }

            } else {
                if (cachedLines[idx] != null) {
                    sendPacketRemoveScore(name);
                    cachedLines[idx] = null;
                }
            }
        }
    }

    private String[] split(String line) {
        if (lineLimit == -1 || line.length() < lineLimit)
            return new String[] {line, ""};

        String prefix = line.substring(0, lineLimit);
        String suffix = line.substring(lineLimit);

        if (prefix.endsWith("§")) {
            prefix = prefix.replaceAll("§$", "");
            suffix = "§" + suffix;

        } else if (prefix.contains("§")) {
            suffix = ChatColor.getLastColors(prefix) + suffix;

        } else {
            suffix = ChatColor.RESET + suffix;
        }

        if (suffix.length() > lineLimit)
            suffix = suffix.substring(0, lineLimit);

        return new String[] {prefix, suffix};
    }


    public Sideboard getSideboard() {
        return sideboard;
    }

    public static String convertJsonToString(@NotNull Player player, @NotNull String json) {
        try {
            return SideboardPlugin.convertJsonToString(player, json);
        } catch (CommandSyntaxException e){
            System.out.println(e.getMessage());
            return ChatColor.DARK_RED + "json/perms error";
        }
    }


    private void sendPacketAddObjective(WrappedChatComponent title) {
        WrapperPlayServerScoreboardObjective wrap = new WrapperPlayServerScoreboardObjective();
        wrap.setName(objectiveName);
        wrap.setDisplayName(title);
        wrap.setMode(WrapperPlayServerScoreboardObjective.Mode.ADD_OBJECTIVE);
        wrap.getHandle().setMeta("sideboardHandling", true);
        wrap.sendPacket(player);
    }

    private void sendPacketUpdateObjective(WrappedChatComponent title) {
        WrapperPlayServerScoreboardObjective wrap = new WrapperPlayServerScoreboardObjective();
        wrap.setName(objectiveName);
        wrap.setDisplayName(title);
        wrap.setMode(WrapperPlayServerScoreboardObjective.Mode.UPDATE_VALUE);
        wrap.getHandle().setMeta("sideboardHandling", true);
        wrap.sendPacket(player);
    }

    private void sendPacketRemoveObjective() {
        WrapperPlayServerScoreboardObjective wrap = new WrapperPlayServerScoreboardObjective();
        wrap.setName(objectiveName);
        wrap.setMode(WrapperPlayServerScoreboardObjective.Mode.REMOVE_OBJECTIVE);
        wrap.getHandle().setMeta("sideboardHandling", true);
        wrap.sendPacket(player);
    }

    private void sendPacketSetSidebarSlot() {
        WrapperPlayServerScoreboardDisplayObjective wrap = new WrapperPlayServerScoreboardDisplayObjective();
        wrap.setPosition(1);  // sidebar
        wrap.setScoreName(objectiveName);
        wrap.getHandle().setMeta("sideboardHandling", true);
        wrap.sendPacket(player);
    }

    private void sendPacketUpdateScore(String name, int score) {
        WrapperPlayServerScoreboardScore wrap = new WrapperPlayServerScoreboardScore();
        wrap.setObjectiveName(objectiveName);
        wrap.setScoreboardAction(EnumWrappers.ScoreboardAction.CHANGE);
        wrap.setScoreName(name);
        wrap.setValue(score);
        wrap.getHandle().setMeta("sideboardHandling", true);
        wrap.sendPacket(player);
    }

    private void sendPacketRemoveScore(String name) {
        WrapperPlayServerScoreboardScore wrap = new WrapperPlayServerScoreboardScore();
        wrap.setObjectiveName(objectiveName);
        wrap.setScoreboardAction(EnumWrappers.ScoreboardAction.REMOVE);
        wrap.setScoreName(name);
        wrap.getHandle().setMeta("sideboardHandling", true);
        wrap.sendPacket(player);
    }

    private void sendPacketAddTeam(String team, WrappedChatComponent prefix, WrappedChatComponent suffix, List<String> entities) {
        PacketContainer packet = new PacketContainer(PacketType.Play.Server.SCOREBOARD_TEAM);
        packet.getModifier().writeDefaults();
        packet.getStrings().write(0, team);  // team name
        // afterCavesAndCliffsUpdate (https://github.com/r4g3baby/SimpleScore/blob/main/src/main/kotlin/com/r4g3baby/simplescore/scoreboard/handlers/ProtocolScoreboard.kt#L120)
        packet.getOptionalStructures().read(0).ifPresent(struct -> {
            struct.getChatComponents().write(0, WrappedChatComponent.fromText(team));  // display name
            struct.getChatComponents().write(1, prefix);  // prefix
            struct.getChatComponents().write(2, suffix);  // suffix
            packet.getOptionalStructures().write(0, Optional.of(struct));
        });

        packet.getIntegers().write(0, 0);  // mode - new team
        packet.getSpecificModifier(Collection.class).write(0, entities);  // entities
        packet.setMeta("sideboardHandling", true);
        ProtocolLibrary.getProtocolManager().sendServerPacket(player, packet);
    }

    private void sendPacketRemoveTeam(String team) {
        WrapperPlayServerScoreboardTeam wrap = new WrapperPlayServerScoreboardTeam();
        wrap.setName(team);
        wrap.getHandle().setMeta("sideboardHandling", true);
        wrap.sendPacket(player);
    }

    private void sendPacketUpdateTeam(String team, WrappedChatComponent prefix, WrappedChatComponent suffix) {
        PacketContainer packet = new PacketContainer(PacketType.Play.Server.SCOREBOARD_TEAM);
        packet.getModifier().writeDefaults();
        packet.getStrings().write(0, team);  // team name

        packet.getOptionalStructures().read(0).ifPresent(struct -> {
            struct.getChatComponents().write(0, WrappedChatComponent.fromText(team));  // display name
            struct.getChatComponents().write(1, prefix);  // prefix
            struct.getChatComponents().write(2, suffix);  // suffix
            packet.getOptionalStructures().write(0, Optional.of(struct));
        });
        packet.getIntegers().write(0, 2);  // mode - update team info
        packet.setMeta("sideboardHandling", true);
        ProtocolLibrary.getProtocolManager().sendServerPacket(player, packet);
    }

}
