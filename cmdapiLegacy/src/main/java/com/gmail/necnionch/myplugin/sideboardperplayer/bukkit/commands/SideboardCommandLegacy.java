package com.gmail.necnionch.myplugin.sideboardperplayer.bukkit.commands;

import com.gmail.necnionch.myplugin.commandextensionlib.bukkit.CommandExtensionLib;
import com.gmail.necnionch.myplugin.sideboardperplayer.bukkit.Sideboard;
import com.gmail.necnionch.myplugin.sideboardperplayer.bukkit.SideboardManager;
import com.gmail.necnionch.myplugin.sideboardperplayer.bukkit.SideboardPlugin;
import com.mojang.brigadier.exceptions.CommandExceptionType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import dev.jorel.commandapi.CommandAPI;
import dev.jorel.commandapi.CommandAPICommand;
import dev.jorel.commandapi.arguments.EntitySelectorArgument;
import dev.jorel.commandapi.arguments.GreedyStringArgument;
import dev.jorel.commandapi.arguments.IntegerArgument;
import dev.jorel.commandapi.arguments.StringArgument;
import dev.jorel.commandapi.exceptions.WrapperCommandSyntaxException;
import dev.jorel.commandapi.wrappers.NativeProxyCommandSender;
import net.md_5.bungee.api.ChatColor;
import net.md_5.bungee.api.chat.BaseComponent;
import net.md_5.bungee.api.chat.ComponentBuilder;
import net.md_5.bungee.api.chat.TextComponent;
import net.md_5.bungee.api.chat.TranslatableComponent;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.List;
import java.util.stream.Stream;


public class SideboardCommandLegacy implements ICommand {
    public static final String CMD_NAME = "sideboard";
    private final SideboardManager mgr;

    public SideboardCommandLegacy(SideboardPlugin plugin, SideboardManager manager) {
        mgr = manager;
    }

    @Override
    public void register(JavaPlugin owner) {

        new CommandAPICommand(CMD_NAME)
                .withPermission("sideboardperplayer.command.sideboard")
                .withSubcommand(new CommandAPICommand("addboard")
                        .withArguments(new StringArgument("boardName"))
                        .executes(this::execAddBoard)
                )
                .withSubcommand(new CommandAPICommand("removeboard")
                        .withArguments(new StringArgument("boardName").overrideSuggestions(this::getBoardNames))
                        .executes(this::execRemoveBoard)
                )
                .withSubcommand(new CommandAPICommand("settitle")
                        .withArguments(
                                new StringArgument("boardName").overrideSuggestions(this::getBoardNames),
                                new GreedyStringArgument("json")
                        )
                        .executes(this::execSetTitle)
                )
                .withSubcommand(new CommandAPICommand("setline")
                        .withArguments(
                                new StringArgument("boardName").overrideSuggestions(this::getBoardNames),
                                new IntegerArgument("line", 1, 15),
                                new GreedyStringArgument("json")
                        )
                        .executes(this::execSetLine)
                )
                .withSubcommand(new CommandAPICommand("removeline")
                        .withArguments(
                                new StringArgument("boardName").overrideSuggestions(this::getBoardNames),
                                new IntegerArgument("line", 1, 15)
                        )
                        .executes(this::execRemoveLine)
                )
                .withSubcommand(new CommandAPICommand("insertline")
                        .withArguments(
                                new StringArgument("boardName").overrideSuggestions(this::getBoardNames),
                                new IntegerArgument("line", 1, 15),
                                new GreedyStringArgument("json")
                        )
                        .executes(this::execInsertLine)
                )
                .withSubcommand(new CommandAPICommand("show")
                            .withArguments(
                                    new EntitySelectorArgument("targets", EntitySelectorArgument.EntitySelector.MANY_ENTITIES),
                                    new StringArgument("boardName").overrideSuggestions(this::getBoardNames)
                            )
                            .executes(this::execShow)
                    )
                .withSubcommand(new CommandAPICommand("hide")
                        .withArguments(
                                new EntitySelectorArgument("targets", EntitySelectorArgument.EntitySelector.MANY_PLAYERS)
                        )
                        .executes(this::execHide)
                )
                .withSubcommand(new CommandAPICommand("json")
                        .withArguments(new GreedyStringArgument("json"))
                        .executesNative(this::execTestJson)
                )
                .register();

    }

    @Override
    public void unregister(JavaPlugin owner) {
        CommandAPI.unregister(CMD_NAME, true);
    }

    private String[] getBoardNames() {
        return Stream.of(mgr.getBoards()).map(Sideboard::getName).toArray(String[]::new);
    }

    private String[] getBoardNames(CommandSender s, Object[] a) {
        return getBoardNames();
    }


    private void execAddBoard(CommandSender sender, Object[] objects) {
        try {
            String boardName = (String) objects[0];

            if (mgr.getBoard(boardName) != null) {
                sender.spigot().sendMessage(new ComponentBuilder("既に存在する名前です。").color(ChatColor.RED).create());
                return;
            }

            Sideboard board = mgr.addBoard(boardName);
            sender.spigot().sendMessage(new TextComponent("新しいボード " + board.getName() + " を追加しました。"));


        } catch (Throwable e) {
            e.printStackTrace();
            BaseComponent component = new TranslatableComponent("command.failed");
            component.setColor(ChatColor.RED);
            sender.spigot().sendMessage(component);
        }
    }

    private void execRemoveBoard(CommandSender sender, Object[] objects) {
        try {
            String boardName = (String) objects[0];

            if (mgr.removeBoard(boardName) != null) {
                sender.spigot().sendMessage(new TextComponent("ボード " + boardName + " を削除しました。"));
                return;
            }

            sender.spigot().sendMessage(new ComponentBuilder("そのボードは存在しません。").color(ChatColor.RED).create());


        } catch (Throwable e) {
            e.printStackTrace();
            BaseComponent component = new TranslatableComponent("command.failed");
            component.setColor(ChatColor.RED);
            sender.spigot().sendMessage(component);
        }
    }

    private void execSetTitle(CommandSender sender, Object[] objects) throws WrapperCommandSyntaxException {
        try {
            String boardName = (String) objects[0];
            String json = (String) objects[1];
            Sideboard board = mgr.getBoard(boardName);

            if (board == null) {
                sender.spigot().sendMessage(new ComponentBuilder("そのボードはありません。").color(ChatColor.RED).create());
                return;
            }

            if (sender instanceof Entity)
                CommandExtensionLib.getAPI().parseTellrawJson(sender, (Entity) sender, json);

            board.setTitleJson(json);
            sender.spigot().sendMessage(new TextComponent("タイトルを変更しました。"));

        } catch (IllegalArgumentException e) {
            if (e.getCause() instanceof CommandSyntaxException)
                throw new WrapperCommandSyntaxException(((CommandSyntaxException) e.getCause()));
            throw e;

        } catch (Throwable e) {
            e.printStackTrace();
            BaseComponent component = new TranslatableComponent("command.failed");
            component.setColor(ChatColor.RED);
            sender.spigot().sendMessage(component);
        }
    }

    private void execSetLine(CommandSender sender, Object[] objects) throws WrapperCommandSyntaxException {
        try {
            String boardName = (String) objects[0];
            int line = (int) objects[1];
            String json = (String) objects[2];

            Sideboard board = mgr.getBoard(boardName);

            if (board == null) {
                sender.spigot().sendMessage(new ComponentBuilder("そのボードはありません。").color(ChatColor.RED).create());
                return;
            }

            if (sender instanceof Entity)
                CommandExtensionLib.getAPI().parseTellrawJson(sender, (Entity) sender, json);

            board.setLineJson(line, json);
            sender.spigot().sendMessage(new TextComponent("ラインテキストを変更しました。"));


        } catch (IllegalArgumentException e) {
            if (e.getCause() instanceof CommandSyntaxException)
                throw new WrapperCommandSyntaxException(((CommandSyntaxException) e.getCause()));
            throw e;

        } catch (Throwable e) {
            e.printStackTrace();
            BaseComponent component = new TranslatableComponent("command.failed");
            component.setColor(ChatColor.RED);
            sender.spigot().sendMessage(component);
        }
    }

    private void execRemoveLine(CommandSender sender, Object[] objects) {
        try {
            String boardName = (String) objects[0];
            int line = (int) objects[1];

            Sideboard board = mgr.getBoard(boardName);

            if (board == null) {
                sender.spigot().sendMessage(new ComponentBuilder("そのボードはありません。").color(ChatColor.RED).create());
                return;
            }

            board.setLineJson(line, null);
            sender.spigot().sendMessage(new TextComponent("ラインを削除しました。"));


        } catch (Throwable e) {
            e.printStackTrace();
            BaseComponent component = new TranslatableComponent("command.failed");
            component.setColor(ChatColor.RED);
            sender.spigot().sendMessage(component);
        }
    }

    private void execInsertLine(CommandSender sender, Object[] objects) throws WrapperCommandSyntaxException {
        try {
            String boardName = (String) objects[0];
            int line = (int) objects[1];
            String json = (String) objects[2];

            Sideboard board = mgr.getBoard(boardName);

            if (board == null) {
                sender.spigot().sendMessage(new ComponentBuilder("そのボードはありません。").color(ChatColor.RED).create());
                return;
            }

            if (sender instanceof Entity)
                CommandExtensionLib.getAPI().parseTellrawJson(sender, (Entity) sender, json);

            board.insertLineJson(line, json);
            sender.spigot().sendMessage(new TextComponent("ラインテキストを変更しました。"));


        } catch (IllegalArgumentException e) {
            if (e.getCause() instanceof CommandSyntaxException)
                throw new WrapperCommandSyntaxException(((CommandSyntaxException) e.getCause()));
            throw e;

        } catch (Throwable e) {
            e.printStackTrace();
            BaseComponent component = new TranslatableComponent("command.failed");
            component.setColor(ChatColor.RED);
            sender.spigot().sendMessage(component);
        }
    }

    private void execShow(CommandSender sender, Object[] objects) {
        try {
            //noinspection unchecked
            List<Player> players = (List<Player>) objects[0];
            String boardName = (String) objects[1];

            Sideboard board = mgr.getBoard(boardName);

            if (board == null) {
                sender.spigot().sendMessage(new ComponentBuilder("そのボードはありません。").color(ChatColor.RED).create());
                return;
            }

            for (Player p : players) {
                mgr.removePlayerBoard(p);
                board.addPlayer(p);
            }
            sender.spigot().sendMessage(new TextComponent("表示するプレイヤーを変更しました。"));


        } catch (Throwable e) {
            e.printStackTrace();
            BaseComponent component = new TranslatableComponent("command.failed");
            component.setColor(ChatColor.RED);
            sender.spigot().sendMessage(component);
        }
    }

    private void execHide(CommandSender sender, Object[] objects) {
        try {
            //noinspection unchecked
            List<Player> players = (List<Player>) objects[0];

            for (Player p : players)
                mgr.removePlayerBoard(p);
            sender.spigot().sendMessage(new TextComponent("表示するプレイヤーを変更しました。"));


        } catch (Throwable e) {
            e.printStackTrace();
            BaseComponent component = new TranslatableComponent("command.failed");
            component.setColor(ChatColor.RED);
            sender.spigot().sendMessage(component);
        }
    }


    private String execTestJson(NativeProxyCommandSender sender, Object[] objects) throws WrapperCommandSyntaxException {
        String json = (String) objects[0];
        String text;

        Entity target;
        if (sender.getCallee() instanceof Entity) {
            target = (Entity) sender.getCallee();
        } else if (sender.getCaller() instanceof Entity) {
            target = (Entity) sender.getCaller();
        } else {
            throw new WrapperCommandSyntaxException(new CommandSyntaxException(new CommandExceptionType() {}, () -> "NOT ENTITY TARGET"));
        }

        try {
            text = CommandExtensionLib.getAPI().parseTellrawJson(sender.getCaller(), target, json);
        } catch (IllegalArgumentException e) {
            if (e.getCause() instanceof CommandSyntaxException)
                throw new WrapperCommandSyntaxException(((CommandSyntaxException) e.getCause()));
            throw e;
        }

        sender.spigot().sendMessage(TextComponent.fromLegacyText(text));
        return text;
    }

}
