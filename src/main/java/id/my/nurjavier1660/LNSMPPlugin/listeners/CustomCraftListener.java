package id.my.nurjavier1660.LNSMPPlugin.listeners;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Set;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.Recipe;

import id.my.nurjavier1660.LNSMPPlugin.LNSMPPlugin;
import id.my.nurjavier1660.LNSMPPlugin.gui.CustomCraftMenu;
import id.my.nurjavier1660.LNSMPPlugin.managers.SpecialItemManager;

public class CustomCraftListener implements Listener {
    private final LNSMPPlugin plugin;
    private final SpecialItemManager specialItemManager;
    private final Set<Integer> gridSlotSet = new HashSet<>();

    public CustomCraftListener(LNSMPPlugin plugin, SpecialItemManager specialItemManager) {
        this.plugin = plugin;
        this.specialItemManager = specialItemManager;
        for (int slot : CustomCraftMenu.GRID_SLOTS) {
            gridSlotSet.add(slot);
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onCraftingTableInteract(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK) {
            return;
        }
        if (event.getHand() != EquipmentSlot.HAND) {
            return;
        }
        Block block = event.getClickedBlock();
        if (block == null || block.getType() != Material.CRAFTING_TABLE) {
            return;
        }

        event.setCancelled(true);
        Player player = event.getPlayer();
        player.openInventory(new CustomCraftMenu().getInventory());
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getInventory().getHolder() instanceof CustomCraftMenu menu)) {
            return;
        }

        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }

        int rawSlot = event.getRawSlot();
        Inventory topInv = event.getInventory();

        if (rawSlot >= 0 && rawSlot < 54) {
            if (rawSlot == CustomCraftMenu.SLOT_CLOSE) {
                event.setCancelled(true);
                player.closeInventory();
                return;
            }

            if (rawSlot == CustomCraftMenu.SLOT_RESULT) {
                event.setCancelled(true);

                if (isValidTreecapicatorRecipe(topInv)) {
                    for (int slot : CustomCraftMenu.GRID_SLOTS) {
                        topInv.setItem(slot, null);
                    }
                    giveOrDrop(player, specialItemManager.createTreecapicator());
                    menu.setInvalidResult();
                    return;
                }

                Recipe vanillaRecipe = findVanillaRecipe(topInv, player);
                if (vanillaRecipe != null) {
                    ItemStack result = vanillaRecipe.getResult().clone();

                    for (int slot : CustomCraftMenu.GRID_SLOTS) {
                        ItemStack item = topInv.getItem(slot);
                        if (item != null && !item.getType().isAir()) {
                            int newAmount = item.getAmount() - 1;
                            if (newAmount <= 0) {
                                topInv.setItem(slot, null);
                            } else {
                                item.setAmount(newAmount);
                                topInv.setItem(slot, item);
                            }
                        }
                    }

                    giveOrDrop(player, result);
                    updatePreview(menu, topInv, player);
                }
                return;
            }

            if (!gridSlotSet.contains(rawSlot)) {
                event.setCancelled(true);
                return;
            }
        }

        Bukkit.getScheduler().runTask(plugin, () -> updatePreview(menu, topInv, player));
    }

    @EventHandler
    public void onInventoryDrag(InventoryDragEvent event) {
        if (!(event.getInventory().getHolder() instanceof CustomCraftMenu menu)) {
            return;
        }
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }
        for (int rawSlot : event.getRawSlots()) {
            if (rawSlot >= 0 && rawSlot < 54 && !gridSlotSet.contains(rawSlot)) {
                event.setCancelled(true);
                return;
            }
        }
        Bukkit.getScheduler().runTask(plugin, () -> updatePreview(menu, event.getInventory(), player));
    }

    @EventHandler
    public void onInventoryClose(InventoryCloseEvent event) {
        if (!(event.getInventory().getHolder() instanceof CustomCraftMenu)) {
            return;
        }
        if (!(event.getPlayer() instanceof Player player)) {
            return;
        }

        Inventory inv = event.getInventory();
        for (int slot : CustomCraftMenu.GRID_SLOTS) {
            ItemStack item = inv.getItem(slot);
            if (item != null && !item.getType().isAir()) {
                giveOrDrop(player, item);
                inv.setItem(slot, null);
            }
        }
    }

    private void updatePreview(CustomCraftMenu menu, Inventory inv, Player player) {
        if (isValidTreecapicatorRecipe(inv)) {
            menu.setValidResult(specialItemManager.createTreecapicator());
            return;
        }

        Recipe vanillaRecipe = findVanillaRecipe(inv, player);
        if (vanillaRecipe != null) {
            menu.setValidResult(vanillaRecipe.getResult());
            return;
        }

        menu.setInvalidResult();
    }

    private Recipe findVanillaRecipe(Inventory inv, Player player) {
        ItemStack[] matrix = new ItemStack[9];
        for (int i = 0; i < 9; i++) {
            matrix[i] = inv.getItem(CustomCraftMenu.GRID_SLOTS[i]);
        }
        return Bukkit.getCraftingRecipe(matrix, player.getWorld());
    }

    private boolean isValidTreecapicatorRecipe(Inventory inv) {
        ItemStack center = inv.getItem(CustomCraftMenu.SLOT_CENTER);
        if (center == null || center.getType() != Material.DIAMOND_AXE || center.getAmount() != 1) {
            return false;
        }

        for (int slot : CustomCraftMenu.GRID_SLOTS) {
            if (slot == CustomCraftMenu.SLOT_CENTER) {
                continue;
            }
            ItemStack item = inv.getItem(slot);
            if (item == null || item.getType() != Material.JUNGLE_LOG || item.getAmount() != 64) {
                return false;
            }
        }
        return true;
    }

    private void giveOrDrop(Player player, ItemStack item) {
        HashMap<Integer, ItemStack> leftover = player.getInventory().addItem(item);
        for (ItemStack drop : leftover.values()) {
            player.getWorld().dropItemNaturally(player.getLocation(), drop);
        }
    }
}
