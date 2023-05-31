package com.gmail.necnionch.myplugin.sideboardperplayer.bukkit.commands;

import com.gmail.necnionch.myplugin.sideboardperplayer.bukkit.CustomBoard;
import com.gmail.necnionch.myplugin.sideboardperplayer.bukkit.SideboardPlugin;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;


public class MainCommand implements ICommand {
    private final SideboardPlugin pl;

    public MainCommand() {
        pl = SideboardPlugin.getInstance();
    }

    public void register(JavaPlugin owner) {
        owner.getCommand("sideboardperplayer").setExecutor(this::onCommand);
        owner.getCommand("sideboardperplayer").setTabCompleter(this::onTabComplete);
    }

    private boolean onCommand(CommandSender sender, Command cmd, String l, String[] args) {
        if (args.length == 0) {
            CustomBoard[] boards = CustomBoard.getBoards();
            sender.sendMessage("boards(" + boards.length + "): " +
                    Stream.of(boards).map(CustomBoard::getObjectiveName).collect(Collectors.joining(", ")));

        } else if (args[0].equalsIgnoreCase("1")) {
//            Scoreboard scoreboard = sbm.getNewScoreboard();
//            Team team = scoreboard.registerNewTeam(args[1]);
//            team.setOption(Team.Option.COLLISION_RULE, Team.OptionStatus.NEVER);
//            team.addEntry(sender.getName());
//
//            Player p = (Player) sender;
//            p.setScoreboard(scoreboard);

        }
        return true;
    }

    private List<String> onTabComplete(CommandSender sender, Command cmd, String l, String[] args) {
        return null;
    }

}
