package id.my.nurjavier1660.LNSMPPlugin.listeners;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDismountEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import id.my.nurjavier1660.LNSMPPlugin.managers.SitManager;

public class SitListener implements Listener {
    private final SitManager sitManager;

    public SitListener(SitManager sitManager) {
        this.sitManager = sitManager;
    }

    @EventHandler
    public void onDismount(EntityDismountEvent event) {
        if (event.getEntity() instanceof Player player) {
            sitManager.handleDismount(player, event.getDismounted());
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        sitManager.unsit(event.getPlayer());
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent event) {
        sitManager.unsit(event.getEntity());
    }
}
