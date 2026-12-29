package id.my.nurjavier1660.LNSMPPlugin.listeners;

import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.event.player.PlayerTeleportEvent.TeleportCause;

import id.my.nurjavier1660.LNSMPPlugin.managers.BackManager;
import id.my.nurjavier1660.LNSMPPlugin.utils.MessageUtil;

public class BackListener implements Listener {
    private final BackManager backManager;

    public BackListener(BackManager backManager) {
        this.backManager = backManager;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onTeleport(PlayerTeleportEvent event) {
        TeleportCause cause = event.getCause();
        if (cause == TeleportCause.COMMAND || cause == TeleportCause.PLUGIN || cause == TeleportCause.UNKNOWN) {
            Location from = event.getFrom();
            Location to = event.getTo();
            if (to != null && from.getWorld().equals(to.getWorld()) && from.distanceSquared(to) < 9.0) {
                return;
            }
            backManager.setLastLocation(event.getPlayer(), from);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onDeath(PlayerDeathEvent event) {
        Player player = event.getEntity();
        backManager.setLastLocation(player, player.getLocation());
        MessageUtil.sendWarn(player, "Gunakan <yellow>/back</yellow> untuk kembali ke lokasi kematianmu.");
    }
}
