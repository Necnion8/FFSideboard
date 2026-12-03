package com.gmail.necnionch.myplugin.sideboardperplayer.bukkit.commands;

import com.gmail.necnionch.myplugin.functionforge.bukkit.util.FFCommandSourceStack;
import com.gmail.necnionch.myplugin.functionforge.bukkit.util.FFUtil;
import com.gmail.necnionch.myplugin.sideboardperplayer.bukkit.Sideboard;
import com.gmail.necnionch.myplugin.sideboardperplayer.bukkit.SideboardManager;
import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import io.papermc.paper.command.brigadier.argument.ArgumentTypes;
import io.papermc.paper.command.brigadier.argument.resolvers.selector.PlayerSelectorArgumentResolver;
import net.kyori.adventure.text.Component;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;

import java.io.IOException;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Stream;

public class SideboardCommand {

    public static final String CMD_NAME = "sideboard";

    private final SideboardManager mgr;

    public SideboardCommand(SideboardManager manager) {
        mgr = manager;
    }

    private boolean isEnabledPlugin() {
//        SideboardPlugin plugin = SideboardPlugin.getInstance();
//        return plugin != null && plugin.isEnabled();
        return true;
    }

    // --------------------------------------------------
    // Command tree
    // --------------------------------------------------

    public void create(LiteralArgumentBuilder<CommandSourceStack> b) {
        b.then(Commands.literal(CMD_NAME)
//                .requires(s -> isEnabledPlugin())
                .then(Commands.literal("addboard")
                        .then(Commands.argument("boardName", StringArgumentType.word())
                                .executes(this::executeAddBoard)
                        )
                )
                .then(Commands.literal("removeboard")
                        .then(Commands.argument("boardName", StringArgumentType.word())
                                .suggests(this::suggestBoardNames)
                                .executes(this::executeRemoveBoard)
                        )
                )
                .then(Commands.literal("settitle")
                        .then(Commands.argument("boardName", StringArgumentType.word())
                                .suggests(this::suggestBoardNames)
                                .then(Commands.argument("json", StringArgumentType.greedyString())
                                        .executes(this::executeSetTitle)
                                )
                        )
                )
                .then(Commands.literal("setline")
                        .then(Commands.argument("boardName", StringArgumentType.word())
                                .suggests(this::suggestBoardNames)
                                .then(Commands.argument("line", IntegerArgumentType.integer(1, 15))
                                        .then(Commands.argument("json", StringArgumentType.greedyString())
                                                .executes(this::executeSetLine)
                                        )
                                )
                        )
                )
                .then(Commands.literal("removeline")
                        .then(Commands.argument("boardName", StringArgumentType.word())
                                .suggests(this::suggestBoardNames)
                                .then(Commands.argument("line", IntegerArgumentType.integer(1, 15))
                                        .executes(this::executeRemoveLine)
                                )
                        )
                )
                .then(Commands.literal("insertline")
                        .then(Commands.argument("boardName", StringArgumentType.word())
                                .suggests(this::suggestBoardNames)
                                .then(Commands.argument("line", IntegerArgumentType.integer(1, 15))
                                        .then(Commands.argument("json", StringArgumentType.greedyString())
                                                .executes(this::executeInsertLine)
                                        )
                                )
                        )
                )
                .then(Commands.literal("show")
                        .then(Commands.argument("targets", ArgumentTypes.players())
                                .then(Commands.argument("boardName", StringArgumentType.word())
                                        .suggests(this::suggestBoardNames)
                                        .executes(this::executeShow)
                                )
                        )
                )
                .then(Commands.literal("hide")
                        .then(Commands.argument("targets", ArgumentTypes.players())
                                .executes(this::executeHide)
                        )
                )
        );
    }

    // --------------------------------------------------
    // Suggestions
    // --------------------------------------------------

    private CompletableFuture<Suggestions> suggestBoardNames(CommandContext<CommandSourceStack> context, SuggestionsBuilder builder) {
        for (String name : getBoardNames()) {
            builder.suggest(name);
        }
        return builder.buildFuture();
    }

    private String[] getBoardNames() {
        return Stream.of(mgr.getBoards())
                .map(Sideboard::getName)
                .toArray(String[]::new);
    }

    // --------------------------------------------------
    // Command source
    // --------------------------------------------------

    private FFCommandSourceStack getSource(CommandContext<CommandSourceStack> context) {
        return FFCommandSourceStack.of(context.getSource());
    }

    private void sendFailure(CommandContext<CommandSourceStack> context, String message) {
        getSource(context).sendFailure(Component.text(message));
    }

    private void sendSuccess(CommandContext<CommandSourceStack> context, String message) {
        getSource(context).sendSuccess(Component.text(message));
    }

    private void handleJsonException(CommandContext<CommandSourceStack> context, Exception exception) throws CommandSyntaxException {
        if (exception.getCause() instanceof CommandSyntaxException syntaxException) {
            throw syntaxException;
        }

        String message = exception.getMessage();
        sendFailure(context, message != null && !message.isBlank() ? "JSONの解析に失敗しました: " + message : "JSONの解析に失敗しました。");
    }

    // --------------------------------------------------
    // Add board
    // --------------------------------------------------

    private int executeAddBoard(CommandContext<CommandSourceStack> context) {
        String boardName = StringArgumentType.getString(context, "boardName");

        if (mgr.getBoard(boardName) != null) {
            sendFailure(context, "既に存在する名前です。");
            return 0;
        }

        Sideboard board = mgr.addBoard(boardName);

        sendSuccess(context, "新しいボード " + board.getName() + " を追加しました。");
        return Command.SINGLE_SUCCESS;
    }

    // --------------------------------------------------
    // Remove board
    // --------------------------------------------------

    private int executeRemoveBoard( CommandContext<CommandSourceStack> context) {
        String boardName = StringArgumentType.getString( context, "boardName");

        if (mgr.removeBoard(boardName) == null) {
            sendFailure(context, "そのボードは存在しません。");
            return 0;
        }

        sendSuccess(context, "ボード " + boardName + " を削除しました。");
        return Command.SINGLE_SUCCESS;
    }

    // --------------------------------------------------
    // Set title
    // --------------------------------------------------

    private int executeSetTitle(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        String boardName = StringArgumentType.getString(context, "boardName");
        String json = StringArgumentType.getString(context, "json");

        try {
            Sideboard board = mgr.getBoard(boardName);
            if (board == null) {
                sendFailure(context, "そのボードは存在しません。");
                return 0;
            }

            CommandSender sender = context.getSource().getSender();
            if (sender instanceof Entity entity) {
                FFUtil.deserializeComponentJson(json, sender, entity);
            }

            board.setTitleJson(json);

            sendSuccess(context, "タイトルを変更しました。");
            return Command.SINGLE_SUCCESS;

        } catch (IllegalArgumentException | IOException e) {
            handleJsonException(context, e);
            return 0;
        }
    }

    // --------------------------------------------------
    // Set line
    // --------------------------------------------------

    private int executeSetLine(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        String boardName = StringArgumentType.getString(context, "boardName");
        int line = IntegerArgumentType.getInteger(context, "line");
        String json = StringArgumentType.getString(context, "json");

        try {
            Sideboard board = mgr.getBoard(boardName);
            if (board == null) {
                sendFailure(context, "そのボードは存在しません。");
                return 0;
            }

            CommandSender sender = context.getSource().getSender();
            if (sender instanceof Entity entity) {
                FFUtil.deserializeComponentJson(json, sender, entity);
            }

            board.setLineJson(line, json);

            sendSuccess(context, "ラインテキストを変更しました。");
            return Command.SINGLE_SUCCESS;

        } catch (IllegalArgumentException | IOException e) {
            handleJsonException(context, e);
            return 0;
        }
    }

    // --------------------------------------------------
    // Remove line
    // --------------------------------------------------

    private int executeRemoveLine(CommandContext<CommandSourceStack> context) {
        String boardName = StringArgumentType.getString(context, "boardName");
        int line = IntegerArgumentType.getInteger(context, "line");

        Sideboard board = mgr.getBoard(boardName);
        if (board == null) {
            sendFailure(context, "そのボードは存在しません。");
            return 0;
        }

        board.setLineJson(line, null);

        sendSuccess(context, "ラインを削除しました。");
        return Command.SINGLE_SUCCESS;
    }

    // --------------------------------------------------
    // Insert line
    // --------------------------------------------------

    private int executeInsertLine(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        String boardName = StringArgumentType.getString(context, "boardName");
        int line = IntegerArgumentType.getInteger(context, "line");
        String json = StringArgumentType.getString(context, "json");

        try {
            Sideboard board = mgr.getBoard(boardName);
            if (board == null) {
                sendFailure(context, "そのボードは存在しません。");
                return 0;
            }

            CommandSender sender = context.getSource().getSender();
            if (sender instanceof Entity entity) {
                FFUtil.deserializeComponentJson(json, sender, entity);
            }

            board.insertLineJson(line, json);

            sendSuccess(context, "ラインテキストを変更しました。");
            return Command.SINGLE_SUCCESS;

        } catch (IllegalArgumentException | IOException e) {
            handleJsonException(context, e);
            return 0;
        }
    }

    // --------------------------------------------------
    // Show board
    // --------------------------------------------------

    private int executeShow(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        String boardName = StringArgumentType.getString( context, "boardName");
        List<Player> players = context.getArgument("targets", PlayerSelectorArgumentResolver.class)
                .resolve(context.getSource())
                .stream()
                .toList();

        Sideboard board = mgr.getBoard(boardName);
        if (board == null) {
            sendFailure(context, "そのボードは存在しません。");
            return 0;
        }

        for (Player player : players) {
            mgr.removePlayerBoard(player);
            board.addPlayer(player);
        }

        sendSuccess(context, "表示するプレイヤーを変更しました。");
        return Command.SINGLE_SUCCESS;
    }

    // --------------------------------------------------
    // Hide board
    // --------------------------------------------------

    private int executeHide(CommandContext<CommandSourceStack> context) throws CommandSyntaxException {
        List<Player> players = context.getArgument("targets", PlayerSelectorArgumentResolver.class)
                .resolve(context.getSource())
                .stream()
                .toList();

        for (Player player : players) {
            mgr.removePlayerBoard(player);
        }

        sendSuccess(context, "表示するプレイヤーを変更しました。");
        return Command.SINGLE_SUCCESS;
    }

}
