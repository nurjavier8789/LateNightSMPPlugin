package id.my.nurjavier1660.LNSMPPlugin.managers;

import java.util.List;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import id.my.nurjavier1660.LNSMPPlugin.LNSMPPlugin;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;

public class TabManager {
    private final LNSMPPlugin plugin;
    private final MiniMessage miniMessage = MiniMessage.miniMessage();
    private BukkitTask updateTask;

    public TabManager(LNSMPPlugin plugin) {
        this.plugin = plugin;
    }

    public void start() {
        stop();

        boolean enabled = plugin.getConfig().getBoolean("tab.enabled", true);
        if (!enabled) {
            return;
        }

        long interval = plugin.getConfig().getLong("tab.update-interval-ticks", 40L);
        if (interval < 10L) {
            interval = 10L;
        }

        updateTask = Bukkit.getScheduler().runTaskTimer(plugin, this::updateAllPlayers, 20L, interval);
    }

    public void stop() {
        if (updateTask != null && !updateTask.isCancelled()) {
            updateTask.cancel();
            updateTask = null;
        }
    }

    public void updateAllPlayers() {
        for (Player player : Bukkit.getOnlinePlayers()) {
            updatePlayer(player);
        }
    }

    public void updatePlayer(Player player) {
        List<String> headerLines = plugin.getConfig().getStringList("tab.header");
        List<String> footerLines = plugin.getConfig().getStringList("tab.footer");
        String nameFormat = plugin.getConfig().getString("tab.player-list-name", "<player>");

        Component header = buildComponent(headerLines, player);
        Component footer = buildComponent(footerLines, player);

        player.sendPlayerListHeaderAndFooter(header, footer);

        String formattedName = replacePlaceholders(nameFormat, player);
        player.playerListName(miniMessage.deserialize(formattedName));
    }

    private Component buildComponent(List<String> lines, Player player) {
        if (lines.isEmpty()) {
            return Component.empty();
        }
        String joined = String.join("\n", lines);
        String parsed = replacePlaceholders(joined, player);
        return miniMessage.deserialize(parsed);
    }

    private String replacePlaceholders(String text, Player player) {
        int online = Bukkit.getOnlinePlayers().size();
        int max = Bukkit.getMaxPlayers();
        int ping = player.getPing();
        double tps = Bukkit.getTPS()[0];
        String tpsFormatted = String.format("%.1f", Math.min(20.0, tps));
        String worldName = player.getWorld().getName();

        return text
                .replace("<player>", player.getName())
                .replace("<online>", String.valueOf(online))
                .replace("<max>", String.valueOf(max))
                .replace("<ping>", String.valueOf(ping))
                .replace("<tps>", tpsFormatted)
                .replace("<world>", worldName);
    }
}
