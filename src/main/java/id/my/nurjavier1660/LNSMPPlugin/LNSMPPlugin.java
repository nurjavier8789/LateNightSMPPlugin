package id.my.nurjavier1660.LNSMPPlugin;

import org.bukkit.event.Listener;
import org.bukkit.plugin.java.JavaPlugin;

import id.my.nurjavier1660.LNSMPPlugin.commands._MainCommand;

public final class LNSMPPlugin extends JavaPlugin implements Listener {
    @Override
    public void onEnable() {
        registerCommand("ping", "Pong!", new _MainCommand());
        
        getLogger().info("Late Night SMP Plugin is active!");
    }

    @Override
    public void onDisable() {
        getLogger().info("Late Night SMP Plugin is disabled!");
        getLogger().info("Have a nice day!");
    }
}