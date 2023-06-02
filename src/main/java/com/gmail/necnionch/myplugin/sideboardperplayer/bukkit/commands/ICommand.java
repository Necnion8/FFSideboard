package com.gmail.necnionch.myplugin.sideboardperplayer.bukkit.commands;

import org.bukkit.plugin.java.JavaPlugin;

public interface ICommand {
    void register(JavaPlugin owner);

    void unregister(JavaPlugin owner);

}
