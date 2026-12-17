package id.my.nurjavier1660.LNSMPPlugin.managers;

import java.io.File;
import java.io.IOException;
import java.util.UUID;

import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

public class DeathManager {
    private final JavaPlugin plugin;
    private final File file;
    private FileConfiguration config;

    public DeathManager(JavaPlugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "deaths.yml");
        reload();
    }

    public void reload() {
        if (!file.exists()) {
            try {
                file.getParentFile().mkdirs();
                file.createNewFile();
            } catch (IOException e) {
                plugin.getLogger().severe("Gagal membuat file deaths.yml: " + e.getMessage());
            }
        }
        this.config = YamlConfiguration.loadConfiguration(file);
    }

    public int getDeaths(UUID uuid) {
        return config.getInt("players." + uuid.toString(), 0);
    }

    public void addDeath(UUID uuid) {
        int current = getDeaths(uuid);
        config.set("players." + uuid.toString(), current + 1);
        save();
    }

    public void setDeaths(UUID uuid, int amount) {
        config.set("players." + uuid.toString(), Math.max(0, amount));
        save();
    }

    private void save() {
        try {
            config.save(file);
        } catch (IOException e) {
            plugin.getLogger().severe("Gagal menyimpan deaths.yml: " + e.getMessage());
        }
    }
}
