package id.my.nurjavier1660.LNSMPPlugin.managers;

import java.util.List;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scoreboard.Score;
import org.bukkit.scoreboard.Criteria;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Scoreboard;

import id.my.nurjavier1660.LNSMPPlugin.utils.PlaceholderUtil;

import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.configuration.file.FileConfiguration;

import io.papermc.paper.scoreboard.numbers.NumberFormat;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;

public class ScoreboardManager {
    private final JavaPlugin plugin;
    private final PlaceholderUtil placeholderUtil;
    private final MiniMessage miniMessage = MiniMessage.miniMessage();
    
    private BukkitTask updateTask;
    private boolean enabled;
    private long updateInterval;
    private String rawTitle;
    private List<String> rawLines;

public ScoreboardManager(JavaPlugin plugin, PlaceholderUtil placeholderUtil) {
    this.plugin = plugin;
    this.placeholderUtil = placeholderUtil;
}

    public void start() {
        stop();
        loadConfig();

        if (!enabled) {
            for (Player player : Bukkit.getOnlinePlayers()) {
                clearScoreboard(player);
            }
            return;
        }

        for (Player player : Bukkit.getOnlinePlayers()) {
            Objective existing = player.getScoreboard().getObjective("lnsmpp_board");
            if (existing != null) {
                existing.displayName(miniMessage.deserialize(rawTitle));
            }
        }

        updateTask = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            for (Player player : Bukkit.getOnlinePlayers()) {
                updateScoreboard(player);
            }
        }, 0L, updateInterval);
    }

    public void stop() {
        if (updateTask != null && !updateTask.isCancelled()) {
            updateTask.cancel();
            updateTask = null;
        }
    }

    private void loadConfig() {
        FileConfiguration config = plugin.getConfig();
        this.enabled = config.getBoolean("scoreboard.enabled", true);
        this.updateInterval = Math.max(1L, config.getLong("scoreboard.update-interval", 20L));
        this.rawTitle = config.getString("scoreboard.title", "<bold><aqua>Late Night SMP</aqua></bold>");
        this.rawLines = config.getStringList("scoreboard.lines");
    }

    public void updateScoreboard(Player player) {
        if (!enabled) {
            return;
        }

        Scoreboard scoreboard = player.getScoreboard();

        if (scoreboard.equals(Bukkit.getScoreboardManager().getMainScoreboard())) {
            scoreboard = Bukkit.getScoreboardManager().getNewScoreboard();
            player.setScoreboard(scoreboard);
        }

        Objective objective = scoreboard.getObjective("lnsmpp_board");
        if (objective == null) {
            Component title = miniMessage.deserialize(rawTitle);
            objective = scoreboard.registerNewObjective("lnsmpp_board", Criteria.DUMMY, title);
            objective.setDisplaySlot(DisplaySlot.SIDEBAR);
            objective.numberFormat(NumberFormat.blank());
        }

        for (String entry : List.copyOf(scoreboard.getEntries())) {
            scoreboard.resetScores(entry);
        }

        int scoreValue = rawLines.size();
        for (int i = 0; i < rawLines.size(); i++) {
            String line = placeholderUtil.parse(player, rawLines.get(i));

            String uniqueEntry = "§" + i;
            Score score = objective.getScore(uniqueEntry);
            score.setScore(scoreValue--);
            score.customName(miniMessage.deserialize(line));
        }
    }

    public void clearScoreboard(Player player) {
        Scoreboard scoreboard = player.getScoreboard();
        Objective objective = scoreboard.getObjective("lnsmpp_board");
        if (objective != null) {
            objective.unregister();
        }
    }
}
