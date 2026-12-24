package id.my.nurjavier1660.LNSMPPlugin.listeners;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.inventory.PrepareAnvilEvent;
import org.bukkit.event.player.PlayerFishEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Vector;

import id.my.nurjavier1660.LNSMPPlugin.managers.SpecialItemManager;
import id.my.nurjavier1660.LNSMPPlugin.utils.MessageUtil;

public class GrapplingHookListener implements Listener {
    private static final long COOLDOWN_MS = 2000L;
    private static final long NO_FALL_DURATION_MS = 5000L;

    private final SpecialItemManager specialItemManager;
    private final Map<UUID, Long> cooldowns = new HashMap<>();
    private final Map<UUID, Long> noFallUntil = new HashMap<>();

    public GrapplingHookListener(SpecialItemManager specialItemManager) {
        this.specialItemManager = specialItemManager;
    }

    @EventHandler
    public void onPlayerFish(PlayerFishEvent event) {
        Player player = event.getPlayer();
        ItemStack hand = player.getInventory().getItemInMainHand();
        ItemStack offHand = player.getInventory().getItemInOffHand();

        if (!specialItemManager.isGrapplingHook(hand) && !specialItemManager.isGrapplingHook(offHand)) {
            return;
        }

        PlayerFishEvent.State state = event.getState();

        if (state == PlayerFishEvent.State.REEL_IN
                || state == PlayerFishEvent.State.IN_GROUND
                || state == PlayerFishEvent.State.CAUGHT_ENTITY) {

            long now = System.currentTimeMillis();
            Long lastUse = cooldowns.get(player.getUniqueId());
            if (lastUse != null && (now - lastUse) < COOLDOWN_MS) {
                double remaining = (COOLDOWN_MS - (now - lastUse)) / 1000.0;
                MessageUtil.sendError(player, String.format("Santai abangkuhh!", remaining));
                return;
            }

            cooldowns.put(player.getUniqueId(), now);

            Location playerLoc = player.getLocation();
            Location hookLoc = event.getHook().getLocation();

            Vector direction = hookLoc.toVector().subtract(playerLoc.toVector());
            double distance = direction.length();
            if (distance < 0.5) {
                return;
            }

            Vector velocity = direction.normalize().multiply(Math.min(distance * 0.45, 2.2));
            velocity.setY(Math.min(Math.max(velocity.getY() + 0.5, 0.45), 1.2));

            player.setVelocity(velocity);
            player.playSound(playerLoc, Sound.ENTITY_MAGMA_CUBE_JUMP, 0.8f, 1.4f);

            noFallUntil.put(player.getUniqueId(), now + NO_FALL_DURATION_MS);
        }
    }

    @EventHandler
    public void onFallDamage(EntityDamageEvent event) {
        if (event.getCause() != EntityDamageEvent.DamageCause.FALL) {
            return;
        }
        if (!(event.getEntity() instanceof Player player)) {
            return;
        }

        Long expireTime = noFallUntil.remove(player.getUniqueId());
        if (expireTime != null && System.currentTimeMillis() <= expireTime) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onPrepareAnvil(PrepareAnvilEvent event) {
        if (specialItemManager.isGrapplingHook(event.getInventory().getFirstItem())
                || specialItemManager.isGrapplingHook(event.getInventory().getSecondItem())) {
            event.setResult(null);
        }
    }
}
