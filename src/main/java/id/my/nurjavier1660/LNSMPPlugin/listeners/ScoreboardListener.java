package id.my.nurjavier1660.LNSMPPlugin.listeners;

import org.bukkit.event.Listener;
import org.bukkit.event.EventHandler;
import org.bukkit.event.player.PlayerJoinEvent;

import id.my.nurjavier1660.LNSMPPlugin.managers.ScoreboardManager;

public class ScoreboardListener implements Listener {
    private final ScoreboardManager scoreboardManager;

    public ScoreboardListener(ScoreboardManager scoreboardManager) {
        this.scoreboardManager = scoreboardManager;
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        scoreboardManager.updateScoreboard(event.getPlayer());
    }
}
