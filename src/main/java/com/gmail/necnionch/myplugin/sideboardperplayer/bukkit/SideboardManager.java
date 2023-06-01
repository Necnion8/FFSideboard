package com.gmail.necnionch.myplugin.sideboardperplayer.bukkit;

import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;

public class SideboardManager implements Runnable {
    private final Map<String, Sideboard> boards = new HashMap<>();

    public SideboardManager() {
    }


    public @Nullable Sideboard getBoard(String name) {
        return boards.get(name);
    }

    public @NotNull Sideboard addBoard(String name) {
        if (boards.containsKey(name))
            throw new IllegalArgumentException("already exists name");

        Sideboard board = new Sideboard(name);
        boards.put(name, board);
        return board;
    }

    public @Nullable Sideboard removeBoard(String name) {
        Sideboard board = boards.remove(name);
        if (board != null)
            board.unregister();
        return board;
    }

    public void removePlayerBoard(Player player) {
        boards.forEach((s, b) -> b.removePlayer(player));
    }

    public Sideboard[] getBoards() {
        return boards.values().toArray(new Sideboard[0]);
    }

    public void unregister() {
        new HashSet<>(boards.keySet()).forEach(this::removeBoard);
    }


    @Override
    public void run() {
        boards.forEach((s, b) -> b.tick());


    }

}
