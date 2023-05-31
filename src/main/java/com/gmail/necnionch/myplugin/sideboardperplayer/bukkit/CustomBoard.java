package com.gmail.necnionch.myplugin.sideboardperplayer.bukkit;

import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

public class CustomBoard {
    private Scoreboard scoreboard;
    private Objective objective;
//    private Map<String, Team> teams;

    private static final Map<String, CustomBoard> BOARD_NAMES = new HashMap<>();


    private CustomBoard(Scoreboard scoreboard, Objective objective) throws IllegalArgumentException {
        this.scoreboard = scoreboard;
        this.objective = objective;
//        this.teams = new HashMap<>();
    }

    public Scoreboard getScoreboard() {
        return scoreboard;
    }

    public String getObjectiveName() {
        return objective.getName();
    }

    public void unregisterAll() {
        new ArrayList<>(scoreboard.getTeams()).forEach(Team::unregister);
        objective.unregister();
    }

    public static void removeBoard(CustomBoard board) {
        BOARD_NAMES.remove(board.objective.getName(), board);
        board.unregisterAll();
    }

    public static boolean isExists(String objectiveName) {
        return BOARD_NAMES.containsKey(objectiveName);
    }

    public static CustomBoard[] getBoards() {
        return BOARD_NAMES.values().toArray(new CustomBoard[0]);
    }

    public static boolean isEmpty() {
        return BOARD_NAMES.isEmpty();
    }

    public static CustomBoard getBoard(String objectiveName) {
        return BOARD_NAMES.get(objectiveName);
    }

}
