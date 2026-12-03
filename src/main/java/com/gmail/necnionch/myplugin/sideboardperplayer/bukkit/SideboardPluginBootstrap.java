package com.gmail.necnionch.myplugin.sideboardperplayer.bukkit;

import com.gmail.necnionch.myplugin.functionforge.bukkit.FunctionForgeFeatures;
import com.gmail.necnionch.myplugin.functionforge.bukkit.feature.Feature;
import com.gmail.necnionch.myplugin.sideboardperplayer.bukkit.commands.SideboardCommand;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.plugin.bootstrap.BootstrapContext;
import io.papermc.paper.plugin.bootstrap.PluginBootstrap;
import io.papermc.paper.plugin.bootstrap.PluginProviderContext;
import org.bukkit.plugin.java.JavaPlugin;

public class SideboardPluginBootstrap implements PluginBootstrap {

    private final SideboardManager manager = new SideboardManager();

    @Override
    public void bootstrap(BootstrapContext context) {
        FunctionForgeFeatures.register(new Feature(context.getPluginMeta(), "sideboard") {
            @Override
            public void registerCommands(LiteralArgumentBuilder<CommandSourceStack> builder) {
                new SideboardCommand(manager).create(builder);
            }
        });
    }

    @Override
    public JavaPlugin createPlugin(PluginProviderContext context) {
        return new SideboardPlugin(manager);
    }

}
