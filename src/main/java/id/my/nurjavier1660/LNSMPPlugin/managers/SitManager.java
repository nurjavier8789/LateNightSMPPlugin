package id.my.nurjavier1660.LNSMPPlugin.managers;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import org.bukkit.Location;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;

public class SitManager {
    private final Map<UUID, ArmorStand> seats = new HashMap<>();
    private final Map<UUID, Location> returnLocations = new HashMap<>();

    public boolean isSitting(Player player) {
        return seats.containsKey(player.getUniqueId());
    }

    public boolean sit(Player player) {
        if (isSitting(player)) {
            unsit(player);
            return false;
        }

        boolean onGround = !player.getLocation().clone().subtract(0, 0.1, 0).getBlock().isPassable();
        if (!onGround) {
            return false;
        }

        Location originalLoc = player.getLocation().clone();
        Location seatLoc = originalLoc.clone();

        seatLoc.setY(originalLoc.getY() + 0.05);

        ArmorStand seat = seatLoc.getWorld().spawn(seatLoc, ArmorStand.class, stand -> {
            stand.setVisible(false);
            stand.setGravity(false);
            stand.setMarker(true);
            stand.setInvulnerable(true);
            stand.setSilent(true);
            stand.setPersistent(false);
            stand.setSmall(false);
        });

        returnLocations.put(player.getUniqueId(), originalLoc);
        seat.addPassenger(player);
        seats.put(player.getUniqueId(), seat);
        return true;
    }

    public void unsit(Player player) {
        UUID uuid = player.getUniqueId();
        ArmorStand seat = seats.remove(uuid);
        Location returnLoc = returnLocations.remove(uuid);

        if (seat != null && !seat.isDead()) {
            seat.removePassenger(player);
            seat.remove();
        }

        if (returnLoc != null && player.isOnline()) {
            returnLoc.setYaw(player.getLocation().getYaw());
            returnLoc.setPitch(player.getLocation().getPitch());
            player.teleport(returnLoc);
        }
    }

    public void handleDismount(Player player, Entity dismounted) {
        ArmorStand seat = seats.get(player.getUniqueId());
        if (seat != null && seat.equals(dismounted)) {
            unsit(player);
        }
    }

    public void clearAll() {
        for (ArmorStand seat : seats.values()) {
            if (seat != null && !seat.isDead()) {
                seat.remove();
            }
        }
        seats.clear();
        returnLocations.clear();
    }
}
