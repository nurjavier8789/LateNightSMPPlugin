package id.my.nurjavier1660.LNSMPPlugin.managers;

import java.io.File;
import java.io.IOException;
import java.time.Duration;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import id.my.nurjavier1660.LNSMPPlugin.LNSMPPlugin;
import net.kyori.adventure.bossbar.BossBar;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.title.Title;

public class CountdownManager {
    public static final ZoneId WIB_ZONE = ZoneId.of("Asia/Jakarta");

    private final LNSMPPlugin plugin;
    private final File file;
    private FileConfiguration config;

    private final Map<String, CountdownEntry> countdowns = new LinkedHashMap<>();
    private final Map<String, BossBar> bossBars = new HashMap<>();
    private BukkitTask task;

    public static class CountdownEntry {
        public final String name;
        public final String displayName;
        public final long startTimeMs;
        public final long targetTimeMs;
        public final boolean bossbar;
        public final boolean sound;
        public final boolean title;
        public final boolean dramatic;
        public long lastAnnouncedSec = -1;

        public CountdownEntry(String name, String displayName, long startTimeMs, long targetTimeMs, boolean bossbar, boolean sound, boolean title, boolean dramatic) {
            this.name = name;
            this.displayName = displayName;
            this.startTimeMs = startTimeMs;
            this.targetTimeMs = targetTimeMs;
            this.bossbar = bossbar;
            this.sound = sound;
            this.title = title;
            this.dramatic = dramatic;
        }
    }

    public CountdownManager(LNSMPPlugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "countdown.yml");
        load();
    }

    public void startTask() {
        stopTask();
        task = Bukkit.getScheduler().runTaskTimer(plugin, this::tick, 10L, 10L);
    }

    public void stopTask() {
        if (task != null) {
            task.cancel();
            task = null;
        }
        for (BossBar bar : bossBars.values()) {
            for (Player p : Bukkit.getOnlinePlayers()) {
                p.hideBossBar(bar);
            }
        }
        bossBars.clear();
    }

    public void load() {
        if (!file.exists()) {
            try {
                file.getParentFile().mkdirs();
                file.createNewFile();
            } catch (IOException e) {
                plugin.getLogger().warning("Gagal membuat countdown.yml: " + e.getMessage());
            }
        }
        config = YamlConfiguration.loadConfiguration(file);
        countdowns.clear();

        ConfigurationSection section = config.getConfigurationSection("countdowns");
        if (section != null) {
            long now = System.currentTimeMillis();
            for (String key : section.getKeys(false)) {
                long target = section.getLong(key + ".target", 0);
                if (target <= now) {
                    continue;
                }
                String displayName = section.getString(key + ".display-name", key);
                long start = section.getLong(key + ".start", now);
                boolean bossbar = section.getBoolean(key + ".bossbar", false);
                boolean sound = section.getBoolean(key + ".sound", false);
                boolean title = section.getBoolean(key + ".title", false);
                boolean dramatic = section.getBoolean(key + ".dramatic", false);

                CountdownEntry entry = new CountdownEntry(key, displayName, start, target, bossbar, sound, title, dramatic);

                countdowns.put(key.toLowerCase(), entry);
                if (bossbar) {
                    createOrUpdateBossBar(entry, (target - now) / 1000L);
                }
            }
        }
        save();
    }

    public void save() {
        config.set("countdowns", null);
        for (CountdownEntry entry : countdowns.values()) {
            String path = "countdowns." + entry.name;
            config.set(path + ".display-name", entry.displayName);
            config.set(path + ".start", entry.startTimeMs);
            config.set(path + ".target", entry.targetTimeMs);
            config.set(path + ".bossbar", entry.bossbar);
            config.set(path + ".sound", entry.sound);
            config.set(path + ".title", entry.title);
            config.set(path + ".dramatic", entry.dramatic);
        }
        try {
            config.save(file);
        } catch (IOException e) {
            plugin.getLogger().warning("Gagal menyimpan countdown.yml: " + e.getMessage());
        }
    }

    public void addCountdown(CountdownEntry entry) {
        String key = entry.name.toLowerCase();
        removeBossBar(key);
        countdowns.put(key, entry);
        save();

        long remainingSec = Math.max(0, (entry.targetTimeMs - System.currentTimeMillis()) / 1000L);
        if (entry.bossbar) {
            createOrUpdateBossBar(entry, remainingSec);
        }
    }

    public boolean stopCountdown(String name) {
        String key = name.toLowerCase();
        CountdownEntry removed = countdowns.remove(key);
        if (removed != null) {
            removeBossBar(key);
            save();
            return true;
        }
        return false;
    }

    public Collection<CountdownEntry> getCountdowns() {
        return Collections.unmodifiableCollection(countdowns.values());
    }

    public CountdownEntry getNearestCountdown() {
        long now = System.currentTimeMillis();
        return countdowns.values().stream()
                .filter(e -> e.targetTimeMs > now)
                .min(Comparator.comparingLong(e -> e.targetTimeMs))
                .orElse(null);
    }

    public String getPlaceholderTime() {
        CountdownEntry nearest = getNearestCountdown();
        if (nearest == null) return "";
        long remainingSec = (long) Math.ceil((nearest.targetTimeMs - System.currentTimeMillis()) / 1000.0);
        return formatDuration(remainingSec);
    }

    public String getPlaceholderName() {
        CountdownEntry nearest = getNearestCountdown();
        return nearest == null ? "" : nearest.displayName;
    }

    public void showBossBarsToPlayer(Player player) {
        for (BossBar bar : bossBars.values()) {
            player.showBossBar(bar);
        }
    }

    private void tick() {
        long now = System.currentTimeMillis();
        List<String> finishedKeys = new ArrayList<>();

        for (Map.Entry<String, CountdownEntry> mapEntry : countdowns.entrySet()) {
            String key = mapEntry.getKey();
            CountdownEntry entry = mapEntry.getValue();

            long remainMs = entry.targetTimeMs - now;
            long remainingSec = (long) Math.ceil(remainMs / 1000.0);

            if (remainingSec <= 0) {
                finishedKeys.add(key);
                handleFinish(entry);
                continue;
            }

            if (entry.lastAnnouncedSec != remainingSec) {
                entry.lastAnnouncedSec = remainingSec;

                if (entry.bossbar) {
                    createOrUpdateBossBar(entry, remainingSec);
                }

                if (isMilestone(remainingSec)) {
                    broadcastMilestone(entry, remainingSec);
                }
            }
        }

        if (!finishedKeys.isEmpty()) {
            for (String key : finishedKeys) {
                countdowns.remove(key);
                removeBossBar(key);
            }
            save();
        }
    }

    private boolean isMilestone(long sec) {
        return sec == 86400 || sec == 3600 || sec == 1800 || sec == 600
                || sec == 300 || sec == 60 || sec == 30
                || (sec <= 10 && sec >= 1);
    }

    private void broadcastMilestone(CountdownEntry entry, long sec) {
        String formatted = formatDuration(sec);
        Component chatMsg = Component.text("[Countdown] ", NamedTextColor.GOLD)
                .append(Component.text(entry.displayName, NamedTextColor.YELLOW))
                .append(Component.text(" dalam ", NamedTextColor.GRAY))
                .append(Component.text(formatted, NamedTextColor.AQUA))
                .append(Component.text("!", NamedTextColor.GRAY));

        for (Player p : Bukkit.getOnlinePlayers()) {
            p.sendMessage(chatMsg);

            if (sec <= 10) {
                if (entry.sound) {
                    p.playSound(p.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 1.0f, 1.2f);
                }
                if (entry.title) {
                    p.showTitle(Title.title(
                            Component.text(String.valueOf(sec), NamedTextColor.GOLD, TextDecoration.BOLD),
                            Component.text(entry.displayName, NamedTextColor.YELLOW),
                            Title.Times.times(Duration.ZERO, Duration.ofMillis(900), Duration.ofMillis(200))
                    ));
                }
            }
        }
    }

    private void handleFinish(CountdownEntry entry) {
        Component chatMsg = Component.text("[Countdown] ", NamedTextColor.GOLD)
                .append(Component.text(entry.displayName + " telah dimulai!", NamedTextColor.GREEN, TextDecoration.BOLD));

        for (Player p : Bukkit.getOnlinePlayers()) {
            p.sendMessage(chatMsg);

            if (entry.sound) {
                p.playSound(p.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1.0f, 1.0f);
                p.playSound(p.getLocation(), Sound.ENTITY_FIREWORK_ROCKET_LAUNCH, 1.0f, 1.0f);
            }
            if (entry.title) {
                p.showTitle(Title.title(
                        Component.text(entry.displayName, NamedTextColor.GREEN, TextDecoration.BOLD),
                        Component.text("Waktunya telah tiba!", NamedTextColor.YELLOW),
                        Title.Times.times(Duration.ofMillis(200), Duration.ofSeconds(3), Duration.ofSeconds(1))
                ));
            }
        }
    }

    private void createOrUpdateBossBar(CountdownEntry entry, long remainingSec) {
        String key = entry.name.toLowerCase();
        long totalMs = Math.max(1000L, entry.targetTimeMs - entry.startTimeMs);
        long remainMs = Math.max(0L, entry.targetTimeMs - System.currentTimeMillis());
        float progress = Math.max(0f, Math.min(1f, (float) remainMs / totalMs));

        Component barTitle = Component.text(entry.displayName + " • ", NamedTextColor.GOLD)
                .append(Component.text(formatDuration(remainingSec), NamedTextColor.AQUA));

        BossBar bar = bossBars.get(key);
        if (bar == null) {
            bar = BossBar.bossBar(barTitle, progress, BossBar.Color.YELLOW, BossBar.Overlay.PROGRESS);
            bossBars.put(key, bar);
            for (Player p : Bukkit.getOnlinePlayers()) {
                p.showBossBar(bar);
            }
        } else {
            bar.name(barTitle);
            bar.progress(progress);
        }
    }

    private void removeBossBar(String key) {
        BossBar bar = bossBars.remove(key);
        if (bar != null) {
            for (Player p : Bukkit.getOnlinePlayers()) {
                p.hideBossBar(bar);
            }
        }
    }

    public static String formatDuration(long totalSeconds) {
        if (totalSeconds < 0) totalSeconds = 0;

        long days = totalSeconds / 86400;
        long years = days / 365;
        long remainingDaysAfterYears = days % 365;
        long months = remainingDaysAfterYears / 30;

        if (years >= 1) {
            if (months > 0) {
                return years + " year(s) " + months + " month(s)";
            }
            return years + " year(s)";
        }

        if (days >= 30) {
            long totalMonths = days / 30;
            return totalMonths + " month(s)";
        }

        if (days >= 1) {
            long hours = (totalSeconds % 86400) / 3600;
            return days + "d " + hours + "h";
        }

        long hours = totalSeconds / 3600;
        long minutes = (totalSeconds % 3600) / 60;
        long seconds = totalSeconds % 60;
        return String.format("%02d:%02d:%02d", hours, minutes, seconds);
    }
}
