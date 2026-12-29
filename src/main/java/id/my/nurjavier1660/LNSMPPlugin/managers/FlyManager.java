package id.my.nurjavier1660.LNSMPPlugin.managers;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import org.bukkit.entity.Player;

public class FlyManager {
    private final Set<UUID> flyingPlayers = new HashSet<>();

    public boolean isFlyEnabled(Player player) {
        return flyingPlayers.contains(player.getUniqueId());
    }

    public boolean toggleFly(Player player) {
        boolean enable = !player.getAllowFlight();
        setFly(player, enable);
        return enable;
    }

    public void setFly(Player player, boolean enable) {
        if (enable) {
            flyingPlayers.add(player.getUniqueId());
            player.setAllowFlight(true);
        } else {
            flyingPlayers.remove(player.getUniqueId());
            player.setAllowFlight(false);
            if (player.isFlying()) {
                player.setFlying(false);
            }
        }
    }

    public void handleJoin(Player player) {
        if (isFlyEnabled(player)) {
            player.setAllowFlight(true);
            boolean onGround = !player.getLocation().clone().subtract(0, 0.1, 0).getBlock().isPassable();
            if (!onGround) {
                player.setFlying(true);
            }
        }
    }

    public void clearAll() {
        flyingPlayers.clear();
    }
}
