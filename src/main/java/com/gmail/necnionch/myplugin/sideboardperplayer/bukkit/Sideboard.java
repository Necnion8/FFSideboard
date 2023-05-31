package com.gmail.necnionch.myplugin.sideboardperplayer.bukkit;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scoreboard.ScoreboardManager;
import org.jetbrains.annotations.Nullable;

import java.util.*;

public class Sideboard {
    private final String name;
    private final ScoreboardManager scoreManager;
    private String titleJson;
    private List<String> linesJson = new ArrayList<>();
    private Map<Player, PlayerBoard> boards = new HashMap<>();


    public Sideboard(String name) {
        this.name = name;
        scoreManager = Bukkit.getScoreboardManager();
    }

    public String getName() {
        return name;
    }

    public void setTitleJson(String json) {
        this.titleJson = json;
    }

    public String getTitleJson() {
        if (titleJson == null) {
            return String.format("\"%s\"", name.replaceAll("\\\\", ""));
        }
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
            linesJson.set(line-1, json);
        } else {
            while (line - 1 > linesJson.size())
                linesJson.add("\"\"");
            linesJson.add(json);
        }
    }

    public void insertLineJson(int line, @Nullable String json) {
        if (line <= linesJson.size()) {
            linesJson.add(line-1, json);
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
        PlayerBoard board = new PlayerBoard(this, player);
        board.hook();
        boards.put(player, board);
    }

    public void removePlayer(Player player) {
        PlayerBoard board = boards.remove(player);
        if (board != null) {
            board.unhook();

        }

    }

    public void unregister() {
        new HashSet<>(boards.keySet()).forEach(this::removePlayer);
    }

    public void tick() {
        boards.forEach((p, b) -> b.tick());
    }


    public ScoreboardManager getScoreboardManager() {
        return scoreManager;
    }

}
