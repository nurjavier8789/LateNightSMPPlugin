package id.my.nurjavier1660.LNSMPPlugin;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.Listener;
import org.bukkit.plugin.java.JavaPlugin;

import id.my.nurjavier1660.LNSMPPlugin.commands.RoleCommand;
import id.my.nurjavier1660.LNSMPPlugin.managers.RoleManager;
import id.my.nurjavier1660.LNSMPPlugin.commands._MainCommand;
import id.my.nurjavier1660.LNSMPPlugin.listeners.ChatListener;
import id.my.nurjavier1660.LNSMPPlugin.listeners.RoleListener;

public final class LNSMPPlugin extends JavaPlugin implements Listener {
    private RoleManager roleManager;

    @Override
    public void onEnable() {
        this.roleManager = new RoleManager(this);

        getServer().getPluginManager().registerEvents(new RoleListener(roleManager), this);
        getServer().getPluginManager().registerEvents(new ChatListener(roleManager), this);

        registerCommand("ping", "Pong!", new _MainCommand());
        registerCommand("role", "Mengelola role dan permission pemain", new RoleCommand(roleManager));
        
        getLogger().info("Late Night SMP Plugin is active!");
    }

    @Override
    public void onDisable() {
        if (roleManager != null) {
            for (Player player : Bukkit.getOnlinePlayers()) {
                roleManager.removePermissions(player);
            }
        }

        getLogger().info("Late Night SMP Plugin is disabled!");
        getLogger().info("Have a nice day!");
    }

    public RoleManager getRoleManager() {
        return roleManager;
    }
}