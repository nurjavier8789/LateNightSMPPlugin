package id.my.nurjavier1660.LNSMPPlugin.managers;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import id.my.nurjavier1660.LNSMPPlugin.LNSMPPlugin;

public class LocationManager {
    private final LNSMPPlugin plugin;
    private File file;
    private FileConfiguration config;

    public LocationManager(LNSMPPlugin plugin) {
        this.plugin = plugin;
        reload();
    }

    public void reload() {
        if (!plugin.getDataFolder().exists()) {
            plugin.getDataFolder().mkdirs();
        }
        file = new File(plugin.getDataFolder(), "warplocation.yml");
        if (!file.exists()) {
            try {
                file.createNewFile();
            } catch (IOException e) {
                plugin.getLogger().severe("Gagal membuat warplocation.yml: " + e.getMessage());
            }
        }
        config = YamlConfiguration.loadConfiguration(file);
    }

    private void save() {
        try {
            config.save(file);
        } catch (IOException e) {
            plugin.getLogger().severe("Gagal menyimpan warplocation.yml: " + e.getMessage());
        }
    }

    private void writeLocation(String path, Location loc) {
        config.set(path + ".world", loc.getWorld().getName());
        config.set(path + ".x", loc.getX());
        config.set(path + ".y", loc.getY());
        config.set(path + ".z", loc.getZ());
        config.set(path + ".yaw", loc.getYaw());
        config.set(path + ".pitch", loc.getPitch());
        save();
    }

    private Location readLocation(String path) {
        if (!config.contains(path + ".world")) {
            return null;
        }
        String worldName = config.getString(path + ".world");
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

    public void setSpawn(Location loc) {
        writeLocation("spawn", loc);
    }

    public Location getSpawn() {
        return readLocation("spawn");
    }

    public void setLobby(Location loc) {
        writeLocation("lobby", loc);
    }

    public Location getLobby() {
        return readLocation("lobby");
    }

    public void setWarp(String name, Location loc) {
        writeLocation("warps." + name.toLowerCase(), loc);
    }

    public Location getWarp(String name) {
        return readLocation("warps." + name.toLowerCase());
    }

    public boolean deleteWarp(String name) {
        String key = "warps." + name.toLowerCase();
        if (!config.contains(key)) {
            return false;
        }
        config.set(key, null);
        save();
        return true;
    }

    public List<String> getWarpNames() {
        ConfigurationSection section = config.getConfigurationSection("warps");
        if (section == null) {
            return Collections.emptyList();
        }
        Set<String> keys = section.getKeys(false);
        return new ArrayList<>(keys);
    }
}
