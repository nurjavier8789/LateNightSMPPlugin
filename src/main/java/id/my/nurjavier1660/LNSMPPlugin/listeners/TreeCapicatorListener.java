package id.my.nurjavier1660.LNSMPPlugin.listeners;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Queue;
import java.util.Set;

import org.bukkit.Tag;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.inventory.PrepareAnvilEvent;
import org.bukkit.event.inventory.PrepareGrindstoneEvent;
import org.bukkit.event.inventory.PrepareItemCraftEvent;
import org.bukkit.event.player.PlayerItemMendEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.Damageable;

import id.my.nurjavier1660.LNSMPPlugin.managers.SpecialItemManager;

public class TreeCapicatorListener implements Listener {
    private static final int MAX_LOGS = 64;
    private static final BlockFace[] NEIGHBORS = {
            BlockFace.UP, BlockFace.DOWN,
            BlockFace.NORTH, BlockFace.SOUTH, BlockFace.EAST, BlockFace.WEST,
            BlockFace.NORTH_EAST, BlockFace.NORTH_WEST, BlockFace.SOUTH_EAST, BlockFace.SOUTH_WEST
    };

    private final SpecialItemManager specialItemManager;
    private final Set<Block> processing = new HashSet<>();

    public TreeCapicatorListener(SpecialItemManager specialItemManager) {
        this.specialItemManager = specialItemManager;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBlockBreak(BlockBreakEvent event) {
        Block startBlock = event.getBlock();
        if (processing.contains(startBlock)) {
            return;
        }

        if (!Tag.LOGS.isTagged(startBlock.getType())) {
            return;
        }

        Player player = event.getPlayer();
        ItemStack tool = player.getInventory().getItemInMainHand();

        if (!specialItemManager.isTreecapicator(tool)) {
            return;
        }

        Set<Block> logs = findConnectedLogs(startBlock);
        if (logs.size() <= 1 || !hasNearbyLeaves(logs)) {
            return;
        }

        logs.remove(startBlock);

        int maxDamage = SpecialItemManager.DIAMOND_AXE_DURABILITY;
        if (tool.getItemMeta() instanceof Damageable dmg && dmg.hasMaxDamage()) {
            maxDamage = dmg.getMaxDamage();
        }

        int brokenCount = 0;
        for (Block log : logs) {
            if (!(tool.getItemMeta() instanceof Damageable dmg)) {
                break;
            }
            if (dmg.getDamage() >= maxDamage - 1) {
                break;
            }

            processing.add(log);
            try {
                log.breakNaturally(tool);
                dmg.setDamage(dmg.getDamage() + 1);
                tool.setItemMeta(dmg);
                brokenCount++;
            } finally {
                processing.remove(log);
            }
        }
    }

    private Set<Block> findConnectedLogs(Block start) {
        Set<Block> visited = new HashSet<>();
        Queue<Block> queue = new ArrayDeque<>();
        queue.add(start);
        visited.add(start);

        while (!queue.isEmpty() && visited.size() < MAX_LOGS) {
            Block current = queue.poll();
            for (BlockFace face : NEIGHBORS) {
                Block neighbor = current.getRelative(face);
                if (!visited.contains(neighbor) && Tag.LOGS.isTagged(neighbor.getType())) {
                    visited.add(neighbor);
                    queue.add(neighbor);
                    if (visited.size() >= MAX_LOGS) {
                        break;
                    }
                }
            }
        }

        return visited;
    }

    private boolean hasNearbyLeaves(Set<Block> logs) {
        BlockFace[] faces = {
                BlockFace.UP, BlockFace.DOWN,
                BlockFace.NORTH, BlockFace.SOUTH, BlockFace.EAST, BlockFace.WEST
        };
        for (Block log : logs) {
            for (BlockFace face : faces) {
                if (Tag.LEAVES.isTagged(log.getRelative(face).getType())) {
                    return true;
                }
            }
        }
        return false;
    }

    @EventHandler
    public void onPrepareAnvil(PrepareAnvilEvent event) {
        ItemStack first = event.getInventory().getFirstItem();
        ItemStack second = event.getInventory().getSecondItem();

        if (specialItemManager.isTreecapicator(first) || specialItemManager.isTreecapicator(second)) {
            event.setResult(null);
        }
    }

    @EventHandler
    public void onPrepareGrindstone(PrepareGrindstoneEvent event) {
        ItemStack upper = event.getInventory().getUpperItem();
        ItemStack lower = event.getInventory().getLowerItem();

        if (specialItemManager.isTreecapicator(upper) || specialItemManager.isTreecapicator(lower)) {
            event.setResult(null);
        }
    }

    @EventHandler
    public void onPrepareCraft(PrepareItemCraftEvent event) {
        for (ItemStack item : event.getInventory().getMatrix()) {
            if (specialItemManager.isTreecapicator(item)) {
                event.getInventory().setResult(null);
                return;
            }
        }
    }

    @EventHandler
    public void onItemMend(PlayerItemMendEvent event) {
        if (specialItemManager.isTreecapicator(event.getItem())) {
            event.setCancelled(true);
        }
    }
}
