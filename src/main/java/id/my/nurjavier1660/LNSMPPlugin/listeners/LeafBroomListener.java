package id.my.nurjavier1660.LNSMPPlugin.listeners;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.inventory.PrepareAnvilEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;

import id.my.nurjavier1660.LNSMPPlugin.managers.SpecialItemManager;
import id.my.nurjavier1660.LNSMPPlugin.utils.MessageUtil;

public class LeafBroomListener implements Listener {
    private static final int RADIUS = 8;
    private static final long COOLDOWN_MS = 1000L;

    private static final Set<Material> SWEEPABLE_MATERIALS = Set.of(
            Material.LEAF_LITTER
    );

    private final SpecialItemManager specialItemManager;
    private final Map<UUID, Long> cooldowns = new HashMap<>();

    public LeafBroomListener(SpecialItemManager specialItemManager) {
        this.specialItemManager = specialItemManager;
    }

    @EventHandler
    public void onBroomUse(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) {
            return;
        }
        Action action = event.getAction();
        if (action != Action.RIGHT_CLICK_AIR && action != Action.RIGHT_CLICK_BLOCK) {
            return;
        }

        Player player = event.getPlayer();
        ItemStack hand = player.getInventory().getItemInMainHand();
        if (!specialItemManager.isLeafBroom(hand)) {
            return;
        }

        event.setCancelled(true);

        long now = System.currentTimeMillis();
        Long lastUse = cooldowns.get(player.getUniqueId());
        if (lastUse != null && (now - lastUse) < COOLDOWN_MS) {
            return;
        }
        cooldowns.put(player.getUniqueId(), now);

        int removedCount = 0;

        for (Entity entity : player.getNearbyEntities(RADIUS, RADIUS, RADIUS)) {
            if (entity instanceof Item itemEntity) {
                ItemStack stack = itemEntity.getItemStack();
                if (SWEEPABLE_MATERIALS.contains(stack.getType())) {
                    removedCount += stack.getAmount();
                    itemEntity.remove();
                }
            }
        }

        Block center = player.getLocation().getBlock();
        for (int x = -RADIUS; x <= RADIUS; x++) {
            for (int y = -2; y <= 2; y++) {
                for (int z = -RADIUS; z <= RADIUS; z++) {
                    Block block = center.getRelative(x, y, z);
                    if (SWEEPABLE_MATERIALS.contains(block.getType())) {
                        block.setType(Material.AIR);
                        removedCount++;
                    }
                }
            }
        }

        player.playSound(player.getLocation(), Sound.ITEM_BRUSH_BRUSHING_GENERIC, 1.0f, 1.2f);
        player.spawnParticle(Particle.SWEEP_ATTACK, player.getLocation().add(0, 1, 0), 3, 2, 0.2, 2);

        if (removedCount > 0) {
            MessageUtil.sendSuccess(player, "Berhasil menyapu " + removedCount + " Leaf Litter!");
        } else {
            MessageUtil.sendWarn(player, "Tidak ada Leaf Litter di sekitar kamu.");
        }
    }

    @EventHandler
    public void onPrepareAnvil(PrepareAnvilEvent event) {
        if (specialItemManager.isLeafBroom(event.getInventory().getFirstItem())
                || specialItemManager.isLeafBroom(event.getInventory().getSecondItem())) {
            event.setResult(null);
        }
    }
}
