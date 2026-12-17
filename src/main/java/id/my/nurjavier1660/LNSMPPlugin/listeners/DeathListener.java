package id.my.nurjavier1660.LNSMPPlugin.listeners;

import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;

import id.my.nurjavier1660.LNSMPPlugin.managers.DeathManager;

public class DeathListener implements Listener {
    private final DeathManager deathManager;

    public DeathListener(DeathManager deathManager) {
        this.deathManager = deathManager;
    }

    @EventHandler
    public void onPlayerDeath(PlayerDeathEvent event) {
        deathManager.addDeath(event.getPlayer().getUniqueId());
    }
}
