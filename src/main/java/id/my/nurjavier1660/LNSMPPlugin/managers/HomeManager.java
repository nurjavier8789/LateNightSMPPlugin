package id.my.nurjavier1660.LNSMPPlugin.managers;

import java.io.File;
import java.util.Set;
import java.util.List;
import java.util.UUID;
import java.util.ArrayList;
import java.io.IOException;
import java.util.Collections;

import org.bukkit.World;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.OfflinePlayer;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

public class HomeManager {
    private final JavaPlugin plugin;
    private final File homesFolder;

    public HomeManager(JavaPlugin plugin) {
        this.plugin = plugin;
        this.homesFolder = new File(plugin.getDataFolder(), "homes");
        if (!homesFolder.exists()) {
            homesFolder.mkdirs();
        }
    }

    private File getPlayerFile(UUID uuid) {
        return new File(homesFolder, uuid.toString() + ".yml");
    }

    private YamlConfiguration loadConfig(UUID uuid) {
        File file = getPlayerFile(uuid);
        if (!file.exists()) {
            return new YamlConfiguration();
        }
        return YamlConfiguration.loadConfiguration(file);
    }

    private void saveConfig(UUID uuid, YamlConfiguration config) {
        try {
            if (!homesFolder.exists()) {
                homesFolder.mkdirs();
            }
            config.save(getPlayerFile(uuid));
        } catch (IOException e) {
            plugin.getLogger().severe("Gagal menyimpan file home untuk UUID " + uuid + ": " + e.getMessage());
        }
    }

    public void setHome(Player player, String rawName) {
        String name = rawName.toLowerCase();
        UUID uuid = player.getUniqueId();
        Location loc = player.getLocation();

        YamlConfiguration config = loadConfig(uuid);
        config.set("playername", player.getName());

        String path = "homes." + name;
        config.set(path + ".world", loc.getWorld().getName());
        config.set(path + ".x", loc.getX());
        config.set(path + ".y", loc.getY());
        config.set(path + ".z", loc.getZ());
        config.set(path + ".yaw", (double) loc.getYaw());
        config.set(path + ".pitch", (double) loc.getPitch());

        saveConfig(uuid, config);
    }

    public boolean deleteHome(UUID uuid, String rawName) {
        String name = rawName.toLowerCase();
        File file = getPlayerFile(uuid);
        if (!file.exists()) {
            return false;
        }

        YamlConfiguration config = YamlConfiguration.loadConfiguration(file);
        String path = "homes." + name;
        if (!config.contains(path)) {
            return false;
        }

        config.set(path, null);
        saveConfig(uuid, config);
        return true;
    }

    public Location getHome(UUID uuid, String rawName) {
        String name = rawName.toLowerCase();
        YamlConfiguration config = loadConfig(uuid);
        String path = "homes." + name;
        if (!config.contains(path)) {
            return null;
        }

        String worldName = config.getString(path + ".world");
        if (worldName == null) {
            return null;
        }

        World world = Bukkit.getWorld(worldName);
        if (world == null) {
            return null;
        }

        double x = config.getDouble(path + ".x");
        double y = config.getDouble(path + ".y");
        double z = config.getDouble(path + ".z");
        float yaw = (float) config.getDouble(path + ".yaw");
        float pitch = (float) config.getDouble(path + ".pitch");

        return new Location(world, x, y, z, yaw, pitch);
    }

    /**
     * Mengambil nama home default: prioritaskan "home", jika tidak ada ambil home pertama.
     */
    public String getDefaultHomeName(UUID uuid) {
        List<String> homes = getHomeNames(uuid);
        if (homes.isEmpty()) {
            return null;
        }
        if (homes.contains("home")) {
            return "home";
        }
        return homes.get(0);
    }

    public List<String> getHomeNames(UUID uuid) {
        YamlConfiguration config = loadConfig(uuid);
        ConfigurationSection section = config.getConfigurationSection("homes");
        if (section == null) {
            return Collections.emptyList();
        }
        Set<String> keys = section.getKeys(false);
        List<String> names = new ArrayList<>(keys);
        Collections.sort(names);
        return names;
    }

    /**
     * Mencari UUID pemain berdasarkan nama (online, offline, atau dari file homes/*.yml).
     */
    public UUID resolveUuid(String playerName) {
        Player online = Bukkit.getPlayerExact(playerName);
        if (online != null) {
            return online.getUniqueId();
        }

        // Cek file di folder homes/ berdasarkan field playername
        File[] files = homesFolder.listFiles((dir, name) -> name.endsWith(".yml"));
        if (files != null) {
            for (File file : files) {
                YamlConfiguration config = YamlConfiguration.loadConfiguration(file);
                String storedName = config.getString("playername");
                if (storedName != null && storedName.equalsIgnoreCase(playerName)) {
                    String baseName = file.getName().replace(".yml", "");
                    try {
                        return UUID.fromString(baseName);
                    } catch (IllegalArgumentException ignored) {
                    }
                }
            }
        }

        OfflinePlayer offline = Bukkit.getOfflinePlayerIfCached(playerName);
        return offline != null ? offline.getUniqueId() : null;
    }

    public String getStoredName(UUID uuid, String fallback) {
        YamlConfiguration config = loadConfig(uuid);
        String name = config.getString("playername");
        return name != null ? name : fallback;
    }

    public record MigrationResult(int playersMigrated, int homesMigrated, int filesSkipped) {}

    public MigrationResult migrateFromEssentials() {
        File essentialsUserdata = new File(plugin.getDataFolder().getParentFile(), "Essentials/userdata");
        if (!essentialsUserdata.exists() || !essentialsUserdata.isDirectory()) {
            return new MigrationResult(-1, 0, 0); // penanda folder tidak ditemukan
        }

        File[] files = essentialsUserdata.listFiles((dir, name) -> name.endsWith(".yml"));
        if (files == null || files.length == 0) {
            return new MigrationResult(0, 0, 0);
        }

        if (!homesFolder.exists()) {
            homesFolder.mkdirs();
        }

        int playersMigrated = 0;
        int homesMigrated = 0;
        int filesSkipped = 0;

        for (File file : files) {
            String baseName = file.getName().replace(".yml", "");
            UUID uuid;
            try {
                uuid = UUID.fromString(baseName);
            } catch (IllegalArgumentException e) {
                filesSkipped++;
                continue;
            }

            YamlConfiguration essConfig = YamlConfiguration.loadConfiguration(file);
            ConfigurationSection homesSection = essConfig.getConfigurationSection("homes");
            if (homesSection == null || homesSection.getKeys(false).isEmpty()) {
                filesSkipped++;
                continue;
            }

            YamlConfiguration targetConfig = new YamlConfiguration();
            String lastName = essConfig.getString("last-account-name");
            if (lastName != null && !lastName.isBlank()) {
                targetConfig.set("playername", lastName);
            }

            int playerHomeCount = 0;
            for (String rawHomeName : homesSection.getKeys(false)) {
                ConfigurationSection homeSec = homesSection.getConfigurationSection(rawHomeName);
                if (homeSec == null) continue;

                String worldName = homeSec.getString("world-name");
                if (worldName == null || worldName.isBlank()) {
                    worldName = homeSec.getString("world");
                }
                if (worldName == null || worldName.isBlank()) {
                    continue;
                }

                String homeName = rawHomeName.toLowerCase();
                String path = "homes." + homeName;
                targetConfig.set(path + ".world", worldName);
                targetConfig.set(path + ".x", homeSec.getDouble("x"));
                targetConfig.set(path + ".y", homeSec.getDouble("y"));
                targetConfig.set(path + ".z", homeSec.getDouble("z"));
                targetConfig.set(path + ".yaw", homeSec.getDouble("yaw"));
                targetConfig.set(path + ".pitch", homeSec.getDouble("pitch"));

                playerHomeCount++;
            }

            if (playerHomeCount > 0) {
                saveConfig(uuid, targetConfig);
                playersMigrated++;
                homesMigrated += playerHomeCount;
            } else {
                filesSkipped++;
            }
        }

        return new MigrationResult(playersMigrated, homesMigrated, filesSkipped);
    }
}
