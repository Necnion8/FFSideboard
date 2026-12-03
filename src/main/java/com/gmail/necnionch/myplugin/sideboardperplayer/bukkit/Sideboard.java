package com.gmail.necnionch.myplugin.sideboardperplayer.bukkit;

import com.gmail.necnionch.myplugin.sideboardperplayer.lib.CompatibleFastBoard;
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
    private @NotNull Component titleComponent;
    private final List<Component> lineComponents = new ArrayList<>();
    private static final Map<Player, PlayerBoard> BOARDS = Maps.newConcurrentMap();


    public Sideboard(String name) {
        this.name = name;
        this.titleComponent = Component.text(name);
        scoreManager = Bukkit.getScoreboardManager();
    }

    public String getName() {
        return name;
    }

    public void setTitle(@Nullable Component component) {
        this.titleComponent = component != null ? component : Component.text(name);
    }

    public @NotNull Component getTitle() {
        return titleComponent;
    }

    public void setLine(int line, @Nullable Component component) {
        if (component == null) {
            if (line <= lineComponents.size()) {
                lineComponents.remove(line - 1);
            }
            return;
        }

        if (line <= lineComponents.size()) {
            lineComponents.set(line - 1, component);
        } else {
            while (line - 1 > lineComponents.size())
                lineComponents.add(Component.empty());
            lineComponents.add(component);
        }
    }

    public void insertLine(int line, @Nullable Component component) {
        if (line <= lineComponents.size()) {
            lineComponents.add(line - 1, component);
        } else {
            while (line - 1 > lineComponents.size())
                lineComponents.add(Component.empty());
            lineComponents.add(component);
        }

        while (lineComponents.size() > 15)
            lineComponents.remove(15);

    }


    public Component[] getLines() {
        return lineComponents.toArray(new Component[0]);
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
            this.board = new CompatibleFastBoard(player);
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
            Component title = SideboardPlugin.resolveComponent(player, titleComponent);
            board.updateTitle(title);

            List<Component> lines = lineComponents.stream()
                    .map(line -> SideboardPlugin.resolveComponent(player, line))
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
