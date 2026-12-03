package com.gmail.necnionch.myplugin.sideboardperplayer.bukkit;

import com.google.common.collect.Maps;
import fr.mrmicky.fastboard.adventure.FastBoard;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.ScoreboardManager;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.*;
import java.util.stream.Collectors;

public class Sideboard {
    private final String name;
    private final ScoreboardManager scoreManager;
    private @NotNull String titleJson;
    private final List<String> linesJson = new ArrayList<>();
    private static final Map<Player, PlayerBoard> BOARDS = Maps.newConcurrentMap();


    public Sideboard(String name) {
        this.name = name;
        this.titleJson = "\"" + name.replaceAll("\\\\", "") + "\"";
        scoreManager = Bukkit.getScoreboardManager();
    }

    public String getName() {
        return name;
    }

    public void setTitleJson(@Nullable String json) {
        if (json != null) {
            this.titleJson = json;
        } else {
            this.titleJson = "\"" + name.replaceAll("\\\\", "") + "\"";
        }
    }

    public @NotNull String getTitleJson() {
        return titleJson;
    }

    public void setLineJson(int line, @Nullable String json) {
        if (json == null) {
            if (line <= linesJson.size()) {
                linesJson.remove(line - 1);
            }
            return;
        }

        if (line <= linesJson.size()) {
            linesJson.set(line - 1, json);
        } else {
            while (line - 1 > linesJson.size())
                linesJson.add("\"\"");
            linesJson.add(json);
        }
    }

    public void insertLineJson(int line, @Nullable String json) {
        if (line <= linesJson.size()) {
            linesJson.add(line - 1, json);
        } else {
            while (line - 1 > linesJson.size())
                linesJson.add("\"\"");
            linesJson.add(json);
        }

        while (linesJson.size() > 15)
            linesJson.remove(15);

    }


    public String[] getLinesJson() {
        return linesJson.toArray(new String[0]);
    }


    public void addPlayer(Player player) {
        removePlayer(player);
        PlayerBoard board = new PlayerBoard(player);
        board.register();
        BOARDS.put(player, board);
    }

    public void removePlayer(Player player) {
        PlayerBoard board = BOARDS.remove(player);
        if (board != null) {
            board.unregister();
        }

    }

    public static boolean isShown(Player player) {
        return BOARDS.containsKey(player);
    }

    public static Set<Player> getShownPlayers() {
        return Collections.unmodifiableSet(BOARDS.keySet());
    }

    public void unregister() {
        new HashSet<>(BOARDS.keySet()).forEach(this::removePlayer);
    }

    public void tick() {
        BOARDS.forEach((p, b) -> b.tick());
    }


    public ScoreboardManager getScoreboardManager() {
        return scoreManager;
    }


    public class PlayerBoard {

        private final FastBoard board;
        private final Player player;

        public PlayerBoard(Player player) {
            board = new FastBoard(player);
            this.player = player;
        }

        public Player getPlayer() {
            return player;
        }

        public FastBoard getBoard() {
            return board;
        }

        public void tick() {
            updateBoard();
        }

        public void register() {
        }

        public void unregister() {
            board.delete();
            restoreDefaultBoard();
        }


        private void updateBoard() {
            Component title = SideboardPlugin.convertJsonToString(player, titleJson);
            board.updateTitle(title);

            List<Component> lines = linesJson.stream()
                    .map(line -> SideboardPlugin.convertJsonToString(player, line))
                    .collect(Collectors.toList());
            Collections.reverse(lines);
            board.updateLines(lines);
        }

        private void restoreDefaultBoard() {
            // restore
            player.getScoreboard().getObjectives().stream()
                    .filter(obj -> DisplaySlot.SIDEBAR.equals(obj.getDisplaySlot()))
                    .forEach(obj -> obj.setDisplaySlot(DisplaySlot.SIDEBAR));
        }

    }

}
