package id.my.nurjavier1660.LNSMPPlugin.managers;

import java.util.ArrayList;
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

        List<String> finalLines = new ArrayList<>();
        for (String rawLine : rawLines) {
            String evaluated = evaluateCondition(player, rawLine);
            if (evaluated == null) {
                continue;
            }
            finalLines.add(placeholderUtil.parse(player, evaluated));
        }

        int scoreValue = finalLines.size();
        for (int i = 0; i < finalLines.size(); i++) {
            String line = finalLines.get(i);

            String uniqueEntry = "§" + i;
            Score score = objective.getScore(uniqueEntry);
            score.setScore(scoreValue--);
            score.customName(miniMessage.deserialize(line));
        }
    }

    private String evaluateCondition(Player player, String rawLine) {
        if (!rawLine.startsWith("[if:")) {
            return rawLine;
        }

        int closeBracket = rawLine.indexOf(']');
        if (closeBracket == -1) {
            return rawLine;
        }

        String condition = rawLine.substring(4, closeBracket).trim();
        String content = rawLine.substring(closeBracket + 1);

        return checkCondition(player, condition) ? content : null;
    }

    private boolean checkCondition(Player player, String condition) {
        // OR (||) — cocok untuk rentang yang melewati tengah malam: ingame_time>=18:00||ingame_time<=04:59
        if (condition.contains("||")) {
            for (String part : condition.split("\\|\\|")) {
                if (checkSingleCondition(player, part.trim())) {
                    return true;
                }
            }
            return false;
        }

        // AND (&&) — cocok untuk rentang biasa: ingame_time>=05:00&&ingame_time<=17:59
        if (condition.contains("&&")) {
            for (String part : condition.split("&&")) {
                if (!checkSingleCondition(player, part.trim())) {
                    return false;
                }
            }
            return true;
        }

        return checkSingleCondition(player, condition);
    }

    private boolean checkSingleCondition(Player player, String condition) {
        String[] operators = {"==", "!=", ">=", "<=", ">", "<"};
        for (String op : operators) {
            int idx = condition.indexOf(op);
            if (idx != -1) {
                String left = condition.substring(0, idx).trim();
                String right = condition.substring(idx + op.length()).trim();

                String cleanLeft = placeholderUtil.parse(player, "%" + left + "%")
                        .replaceAll("<[^>]*>", "")
                        .trim();

                if (op.equals("==")) return cleanLeft.equalsIgnoreCase(right);
                if (op.equals("!=")) return !cleanLeft.equalsIgnoreCase(right);

                try {
                    double numLeft = Double.parseDouble(cleanLeft.replaceAll("[^0-9.-]", ""));
                    double numRight = Double.parseDouble(right.replaceAll("[^0-9.-]", ""));
                    return switch (op) {
                        case ">=" -> numLeft >= numRight;
                        case "<=" -> numLeft <= numRight;
                        case ">" -> numLeft > numRight;
                        case "<" -> numLeft < numRight;
                        default -> false;
                    };
                } catch (NumberFormatException e) {
                    int cmp = cleanLeft.compareToIgnoreCase(right);
                    return switch (op) {
                        case ">=" -> cmp >= 0;
                        case "<=" -> cmp <= 0;
                        case ">" -> cmp > 0;
                        case "<" -> cmp < 0;
                        default -> false;
                    };
                }
            }
        }

        boolean negate = condition.startsWith("!");
        String placeholderName = negate ? condition.substring(1).trim() : condition;

        String parsedValue = placeholderUtil.parse(player, "%" + placeholderName + "%").trim();
        boolean hasValue = !parsedValue.isEmpty()
                && !parsedValue.equalsIgnoreCase("false")
                && !parsedValue.equals("0");

        return negate ? !hasValue : hasValue;
    }

    public void clearScoreboard(Player player) {
        Scoreboard scoreboard = player.getScoreboard();
        Objective objective = scoreboard.getObjective("lnsmpp_board");
        if (objective != null) {
            objective.unregister();
        }
    }
}
