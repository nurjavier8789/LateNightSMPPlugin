package id.my.nurjavier1660.LNSMPPlugin.listeners;

import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import id.my.nurjavier1660.LNSMPPlugin.managers.RoleManager;

public class RoleListener implements Listener {
    private final RoleManager roleManager;

    public RoleListener(RoleManager roleManager) {
        this.roleManager = roleManager;
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onPlayerJoin(PlayerJoinEvent event) {
        roleManager.applyRolePermissions(event.getPlayer());
    }

    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        roleManager.removePermissions(event.getPlayer());
    }
}
