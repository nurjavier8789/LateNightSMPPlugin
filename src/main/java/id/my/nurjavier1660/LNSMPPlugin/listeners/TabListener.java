package id.my.nurjavier1660.LNSMPPlugin.listeners;

import org.bukkit.event.Listener;
import org.bukkit.event.EventHandler;
import org.bukkit.event.player.PlayerJoinEvent;

import id.my.nurjavier1660.LNSMPPlugin.managers.TabManager;

public class TabListener implements Listener {
    private final TabManager tabManager;

    public TabListener(TabManager tabManager) {
        this.tabManager = tabManager;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        tabManager.updatePlayer(event.getPlayer());
    }
}
