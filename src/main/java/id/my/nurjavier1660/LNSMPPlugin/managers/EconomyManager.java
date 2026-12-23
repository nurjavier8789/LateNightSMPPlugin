package id.my.nurjavier1660.LNSMPPlugin.managers;

import java.io.File;
import java.io.IOException;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

public class EconomyManager {
    private final File file;
    private final JavaPlugin plugin;
    private FileConfiguration config;
    private final DecimalFormat rupiahFormat;

    public EconomyManager(JavaPlugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "players.yml");

        DecimalFormatSymbols symbols = new DecimalFormatSymbols(Locale.forLanguageTag("id-ID"));
        symbols.setGroupingSeparator('.');
        this.rupiahFormat = new DecimalFormat("'Rp'#,###", symbols);

        reload();
    }

    public void reload() {
        if (!file.exists()) {
            try {
                file.getParentFile().mkdirs();
                file.createNewFile();
            } catch (IOException e) {
                plugin.getLogger().severe("Gagal membuat players.yml: " + e.getMessage());
            }
        }
        this.config = YamlConfiguration.loadConfiguration(file);
    }

    private String getPath(UUID uuid) {
        return "players." + uuid.toString() + ".balance";
    }

    public long getBalance(UUID uuid) {
        return config.getLong(getPath(uuid), 0L);
    }

    public boolean hasBalance(UUID uuid, long amount) {
        return amount >= 0 && getBalance(uuid) >= amount;
    }

    public void setBalance(UUID uuid, long amount) {
        config.set(getPath(uuid), Math.max(0L, amount));
        save();
    }

    public boolean addBalance(UUID uuid, long amount) {
        if (amount <= 0) {
            return false;
        }
        setBalance(uuid, getBalance(uuid) + amount);
        return true;
    }

    public boolean removeBalance(UUID uuid, long amount) {
        if (amount <= 0 || !hasBalance(uuid, amount)) {
            return false;
        }
        setBalance(uuid, getBalance(uuid) - amount);
        return true;
    }

    public boolean transfer(UUID from, UUID to, long amount) {
        if (amount <= 0 || from.equals(to) || !hasBalance(from, amount)) {
            return false;
        }
        setBalance(from, getBalance(from) - amount);
        setBalance(to, getBalance(to) + amount);
        return true;
    }

    public List<Map.Entry<UUID, Long>> getTopBalances() {
        List<Map.Entry<UUID, Long>> list = new ArrayList<>();
        ConfigurationSection section = config.getConfigurationSection("players");
        if (section == null) {
            return list;
        }

        for (String key : section.getKeys(false)) {
            try {
                UUID uuid = UUID.fromString(key);
                long balance = section.getLong(key + ".balance", 0L);
                list.add(Map.entry(uuid, balance));
            } catch (IllegalArgumentException ignored) {}
        }

        list.sort(Map.Entry.<UUID, Long>comparingByValue(Comparator.reverseOrder()));
        return list;
    }

    public String formatRupiah(long amount) {
        return rupiahFormat.format(amount);
    }

    public String getFormattedBalance(UUID uuid) {
        return formatRupiah(getBalance(uuid));
    }

    private void save() {
        try {
            config.save(file);
        } catch (IOException e) {
            plugin.getLogger().severe("Gagal menyimpan saldo ke players.yml: " + e.getMessage());
        }
    }
}
