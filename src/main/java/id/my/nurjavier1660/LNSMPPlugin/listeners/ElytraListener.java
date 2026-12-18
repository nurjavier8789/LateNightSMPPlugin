package id.my.nurjavier1660.LNSMPPlugin.listeners;

import org.bukkit.entity.Player;
import org.bukkit.event.Listener;
import org.bukkit.event.EventHandler;
import org.bukkit.event.entity.EntityToggleGlideEvent;

import id.my.nurjavier1660.LNSMPPlugin.LNSMPPlugin;

public class ElytraListener implements Listener {
    private final LNSMPPlugin plugin;

    public ElytraListener(LNSMPPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onToggleGlide(EntityToggleGlideEvent event) {
        if (!(event.getEntity() instanceof Player player)) {
            return;
        }

        if (!event.isGliding()) {
            return;
        }

        boolean allowElytra = plugin.getConfig().getBoolean("gameplay.allow-elytra", true);
        if (allowElytra) {
            return;
        }

        if (player.hasPermission("lnsmpp.admin.elytra.bypass")) {
            return;
        }

        event.setCancelled(true);
    }    
}
