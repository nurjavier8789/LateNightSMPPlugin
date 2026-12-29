package id.my.nurjavier1660.LNSMPPlugin.managers;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import org.bukkit.Location;
import org.bukkit.entity.Player;

public class BackManager {
    private final Map<UUID, Location> lastLocations = new HashMap<>();

    public void setLastLocation(Player player, Location location) {
        if (location == null || location.getWorld() == null) {
            return;
        }
        lastLocations.put(player.getUniqueId(), location.clone());
    }

    public Location getLastLocation(Player player) {
        return lastLocations.get(player.getUniqueId());
    }

    public boolean hasLastLocation(Player player) {
        return lastLocations.containsKey(player.getUniqueId());
    }

    public void removeLastLocation(Player player) {
        lastLocations.remove(player.getUniqueId());
    }

    public void clearAll() {
        lastLocations.clear();
    }
}
