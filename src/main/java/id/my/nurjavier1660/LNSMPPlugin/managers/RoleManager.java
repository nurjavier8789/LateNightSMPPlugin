package id.my.nurjavier1660.LNSMPPlugin.managers;

import java.io.File;
import java.util.Set;
import java.util.Map;
import java.util.UUID;
import java.util.HashMap;
import java.util.HashSet;
import java.io.IOException;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.permissions.PermissionAttachment;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

public class RoleManager {
    private final JavaPlugin plugin;
    private final Map<UUID, PermissionAttachment> attachments = new HashMap<>();

    private File rolesFile;
    private FileConfiguration rolesConfig;

    private File playersFile;
    private FileConfiguration playersConfig;

    public RoleManager(JavaPlugin plugin) {
        this.plugin = plugin;
        setupFiles();
    }

    public void setupFiles() {
        if (!plugin.getDataFolder().exists()) {
            plugin.getDataFolder().mkdirs();
        }

        rolesFile = new File(plugin.getDataFolder(), "roles.yml");
        if (!rolesFile.exists()) {
            plugin.saveResource("roles.yml", false);
        }
        rolesConfig = YamlConfiguration.loadConfiguration(rolesFile);

        playersFile = new File(plugin.getDataFolder(), "players.yml");
        if (!playersFile.exists()) {
            try {
                playersFile.createNewFile();
            } catch (IOException e) {
                plugin.getLogger().severe("Gagal membuat file players.yml: " + e.getMessage());
            }
        }
        playersConfig = YamlConfiguration.loadConfiguration(playersFile);
    }

    public void reload() {
        rolesConfig = YamlConfiguration.loadConfiguration(rolesFile);
        playersConfig = YamlConfiguration.loadConfiguration(playersFile);

        for (Player onlinePlayer : Bukkit.getOnlinePlayers()) {
            applyRolePermissions(onlinePlayer);
        }
    }

    public boolean setPlayerRole(UUID uuid, String playerName, String roleName) {
        String normalizedRole = roleName.toLowerCase();

        if (!rolesConfig.contains("roles." + normalizedRole)) {
            return false;
        }

        playersConfig.set("players." + uuid + ".name", playerName);
        playersConfig.set("players." + uuid + ".role", normalizedRole);
        savePlayersFile();

        Player target = Bukkit.getPlayer(uuid);
        if (target != null && target.isOnline()) {
            applyRolePermissions(target);
        }
        return true;
    }

    public String getPlayerRole(UUID uuid) {
        return playersConfig.getString("players." + uuid + ".role", "default").toLowerCase();
    }

    public String getRolePrefix(UUID uuid) {
        String role = getPlayerRole(uuid);
        return rolesConfig.getString("roles." + role + ".prefix", "");
    }

    public Set<String> getAvailableRoles() {
        ConfigurationSection section = rolesConfig.getConfigurationSection("roles");
        return section != null ? section.getKeys(false) : Set.of();
    }

    public void applyRolePermissions(Player player) {
        removePermissions(player);

        String roleName = getPlayerRole(player.getUniqueId());
        PermissionAttachment attachment = player.addAttachment(plugin);

        Set<String> resolvedPermissions = resolvePermissions(roleName, new HashSet<>());
        for (String perm : resolvedPermissions) {
            if (perm.startsWith("-")) {
                attachment.setPermission(perm.substring(1), false);
            } else {
                attachment.setPermission(perm, true);
            }
        }

        player.updateCommands();
        attachments.put(player.getUniqueId(), attachment);
    }

    private Set<String> resolvePermissions(String roleName, Set<String> visited) {
        Set<String> perms = new HashSet<>();
        if (roleName == null || visited.contains(roleName)) {
            return perms;
        }
        visited.add(roleName);

        ConfigurationSection roleSection = rolesConfig.getConfigurationSection("roles." + roleName);
        if (roleSection == null) return perms;

        String parentRole = roleSection.getString("inherit");
        if (parentRole != null && !parentRole.isEmpty()) {
            perms.addAll(resolvePermissions(parentRole, visited));
        }

        perms.addAll(roleSection.getStringList("permissions"));
        return perms;
    }

    public void removePermissions(Player player) {
        PermissionAttachment old = attachments.remove(player.getUniqueId());
        if (old != null) {
            player.removeAttachment(old);
        }
    }

    private void savePlayersFile() {
        try {
            playersConfig.save(playersFile);
        } catch (IOException e) {
            plugin.getLogger().severe("Gagal menyimpan players.yml: " + e.getMessage());
        }
    }
}
