package id.my.nurjavier1660.LNSMPPlugin.managers;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.metadata.FixedMetadataValue;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;

public class VanishManager {
    public static final String PERM_VANISH = "lnsmpp.admin.vanish";
    public static final String PERM_SEE = "lnsmpp.admin.vanish.see";

    private final JavaPlugin plugin;
    private final MiniMessage mm = MiniMessage.miniMessage();
    private final Set<UUID> vanished = new HashSet<>();
    private final BukkitTask actionBarTask;

    private final Component actionBarText = mm.deserialize("<dark_gray>[</dark_gray> <green>VANISH MODE</green> <dark_gray>]</dark_gray>");

    public VanishManager(JavaPlugin plugin) {
        this.plugin = plugin;

        this.actionBarTask = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            for (UUID uuid : vanished) {
                Player staff = Bukkit.getPlayer(uuid);
                if (staff != null && staff.isOnline()) {
                    staff.sendActionBar(actionBarText);
                }
            }
        }, 0L, 20L);
    }

    public boolean isVanished(Player player) {
        return vanished.contains(player.getUniqueId());
    }

    public boolean toggleVanish(Player player) {
        if (isVanished(player)) {
            unvanish(player);
            return false;
        } else {
            vanish(player);
            return true;
        }
    }

    public void vanish(Player player) {
        vanished.add(player.getUniqueId());
        applyVanishState(player);
        player.sendActionBar(actionBarText);

        Component fakeQuit = mm.deserialize("<red>[-]</red> <white>" + player.getName() + "</white> <gray>left the server...</gray>");
        for (Player other : Bukkit.getOnlinePlayers()) {
            if (other.equals(player)) continue;
            if (!other.hasPermission(PERM_SEE)) {
                other.hidePlayer(plugin, player);
                other.sendMessage(fakeQuit);
            }
        }
    }

    public void unvanish(Player player) {
        vanished.remove(player.getUniqueId());
        clearVanishState(player);
        player.sendActionBar(Component.empty());

        Component fakeJoin = mm.deserialize("<green>[+]</green> <white>" + player.getName() + "</white> <gray>join server LNSMP!</gray>");
        for (Player other : Bukkit.getOnlinePlayers()) {
            if (other.equals(player)) continue;
            other.showPlayer(plugin, player);
            if (!other.hasPermission(PERM_SEE)) {
                other.sendMessage(fakeJoin);
            }
        }
    }

    @SuppressWarnings("deprecation")
    private void applyVanishState(Player player) {
        player.setCollidable(false);
        player.setCanPickupItems(false);
        player.setInvulnerable(true);
        player.setMetadata("vanished", new FixedMetadataValue(plugin, true));
    }

    private void clearVanishState(Player player) {
        player.setCollidable(true);
        player.setCanPickupItems(true);
        player.setInvulnerable(false);
        player.removeMetadata("vanished", plugin);
    }

    public void handleJoin(Player joiningPlayer) {
        if (isVanished(joiningPlayer)) {
            applyVanishState(joiningPlayer);
            joiningPlayer.sendActionBar(actionBarText);
            for (Player other : Bukkit.getOnlinePlayers()) {
                if (other.equals(joiningPlayer)) continue;
                if (!other.hasPermission(PERM_SEE)) {
                    other.hidePlayer(plugin, joiningPlayer);
                }
            }
        }

        if (!joiningPlayer.hasPermission(PERM_SEE)) {
            for (UUID uuid : vanished) {
                Player staff = Bukkit.getPlayer(uuid);
                if (staff != null && staff.isOnline() && !staff.equals(joiningPlayer)) {
                    joiningPlayer.hidePlayer(plugin, staff);
                }
            }
        }
    }

    public void handleQuit(Player player) {
        if (isVanished(player)) {
            clearVanishState(player);
        }
    }

    public void clearAll() {
        if (actionBarTask != null && !actionBarTask.isCancelled()) {
            actionBarTask.cancel();
        }
        for (UUID uuid : Set.copyOf(vanished)) {
            Player staff = Bukkit.getPlayer(uuid);
            if (staff != null && staff.isOnline()) {
                unvanish(staff);
            }
        }
        vanished.clear();
    }
}
