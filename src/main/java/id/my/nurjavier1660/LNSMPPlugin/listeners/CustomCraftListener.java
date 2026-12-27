package id.my.nurjavier1660.LNSMPPlugin.listeners;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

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
import org.bukkit.inventory.RecipeChoice;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.inventory.ShapelessRecipe;

import id.my.nurjavier1660.LNSMPPlugin.LNSMPPlugin;
import id.my.nurjavier1660.LNSMPPlugin.gui.CustomCraftMenu;
import id.my.nurjavier1660.LNSMPPlugin.gui.QuickCraftCatalogMenu;
import id.my.nurjavier1660.LNSMPPlugin.managers.SpecialItemManager;
import id.my.nurjavier1660.LNSMPPlugin.utils.MessageUtil;

public class CustomCraftListener implements Listener {
    private final LNSMPPlugin plugin;
    private final SpecialItemManager specialItemManager;
    private final Set<Integer> gridSlotSet = new HashSet<>();

    private final List<QuickCraftEntry> cachedRecipes = new ArrayList<>();

    private final Map<UUID, Map<Integer, QuickCraftEntry>> quickCraftSlotsByPlayer = new HashMap<>();
    private final Map<UUID, List<QuickCraftEntry>> catalogByPlayer = new HashMap<>();
    private final Map<UUID, Long> clickCooldown = new HashMap<>();

    private record QuickCraftEntry(ItemStack result, Map<Material, Integer> cost, boolean isTreecapicator, String desc) {}

    public CustomCraftListener(LNSMPPlugin plugin, SpecialItemManager specialItemManager) {
        this.plugin = plugin;
        this.specialItemManager = specialItemManager;
        for (int slot : CustomCraftMenu.GRID_SLOTS) {
            gridSlotSet.add(slot);
        }
        loadAllRecipes();
    }

    private void loadAllRecipes() {
        cachedRecipes.clear();
        Iterator<Recipe> it = Bukkit.recipeIterator();
        while (it.hasNext()) {
            Recipe recipe = it.next();
            ItemStack result = recipe.getResult();
            if (result.getType().isAir()) {
                continue;
            }

            Map<Material, Integer> cost = new HashMap<>();
            boolean valid = true;

            if (recipe instanceof ShapedRecipe shaped) {
                Map<Character, RecipeChoice> choices = shaped.getChoiceMap();
                for (String row : shaped.getShape()) {
                    for (char c : row.toCharArray()) {
                        if (c == ' ') continue;
                        RecipeChoice choice = choices.get(c);
                        Material mat = extractFirstMaterial(choice);
                        if (mat == null) {
                            valid = false;
                            break;
                        }
                        cost.merge(mat, 1, Integer::sum);
                    }
                    if (!valid) break;
                }
            } else if (recipe instanceof ShapelessRecipe shapeless) {
                for (RecipeChoice choice : shapeless.getChoiceList()) {
                    Material mat = extractFirstMaterial(choice);
                    if (mat == null) {
                        valid = false;
                        break;
                    }
                    cost.merge(mat, 1, Integer::sum);
                }
            } else {
                continue;
            }

            if (valid && !cost.isEmpty()) {
                cachedRecipes.add(new QuickCraftEntry(result.clone(), cost, false, formatCost(cost)));
            }
        }
    }

    private Material extractFirstMaterial(RecipeChoice choice) {
        if (choice instanceof RecipeChoice.MaterialChoice mc && !mc.getChoices().isEmpty()) {
            return mc.getChoices().get(0);
        }
        if (choice instanceof RecipeChoice.ExactChoice ec && !ec.getChoices().isEmpty()) {
            return ec.getChoices().get(0).getType();
        }
        return null;
    }

    private String formatCost(Map<Material, Integer> cost) {
        List<String> parts = new ArrayList<>();
        for (Map.Entry<Material, Integer> e : cost.entrySet()) {
            String name = e.getKey().name().toLowerCase().replace('_', ' ');
            parts.add(e.getValue() + "x " + name);
        }
        return String.join(", ", parts);
    }

    @EventHandler(ignoreCancelled = true)
    public void onCraftingTableInteract(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK || event.getHand() != EquipmentSlot.HAND) {
            return;
        }
        Block block = event.getClickedBlock();
        if (block == null || block.getType() != Material.CRAFTING_TABLE) {
            return;
        }

        event.setCancelled(true);
        openCustomCraft(event.getPlayer());
    }

    public void openCustomCraft(Player player) {
        CustomCraftMenu menu = new CustomCraftMenu();
        player.openInventory(menu.getInventory());
        updateQuickCraft(menu, player);
    }

    private void openCatalog(Player player, int page) {
        List<QuickCraftEntry> available = getAvailableRecipes(player.getInventory());
        catalogByPlayer.put(player.getUniqueId(), available);

        int totalPages = Math.max(1, (int) Math.ceil((double) available.size() / QuickCraftCatalogMenu.ITEMS_PER_PAGE));
        int safePage = Math.max(0, Math.min(page, totalPages - 1));

        QuickCraftCatalogMenu catalogMenu = new QuickCraftCatalogMenu(safePage, totalPages);
        int start = safePage * QuickCraftCatalogMenu.ITEMS_PER_PAGE;
        int end = Math.min(start + QuickCraftCatalogMenu.ITEMS_PER_PAGE, available.size());

        for (int i = start; i < end; i++) {
            QuickCraftEntry entry = available.get(i);
            int maxCraft = calculateMaxCraftable(player.getInventory(), entry.cost());
            catalogMenu.setRecipeItem(i - start, entry.result(), maxCraft, entry.cost());
        }

        player.openInventory(catalogMenu.getInventory());
    }

    @EventHandler
    public void onCatalogClick(InventoryClickEvent event) {
        if (!(event.getInventory().getHolder() instanceof QuickCraftCatalogMenu catalogMenu)) {
            return;
        }
        event.setCancelled(true);

        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }

        int slot = event.getRawSlot();
        int currentPage = catalogMenu.getPage();

        if (slot == QuickCraftCatalogMenu.SLOT_BACK) {
            openCustomCraft(player);
            return;
        }
        if (slot == QuickCraftCatalogMenu.SLOT_PREV && currentPage > 0) {
            openCatalog(player, currentPage - 1);
            return;
        }
        if (slot == QuickCraftCatalogMenu.SLOT_NEXT) {
            openCatalog(player, currentPage + 1);
            return;
        }

        for (int i = 0; i < QuickCraftCatalogMenu.RECIPE_SLOTS.length; i++) {
            if (slot == QuickCraftCatalogMenu.RECIPE_SLOTS[i]) {
                List<QuickCraftEntry> available = catalogByPlayer.get(player.getUniqueId());
                if (available == null) return;
                int index = currentPage * QuickCraftCatalogMenu.ITEMS_PER_PAGE + i;
                if (index >= available.size()) return;

                executeQuickCraft(player, available.get(index), event.isShiftClick());
                openCatalog(player, currentPage);
                return;
            }
        }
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

            if (rawSlot == CustomCraftMenu.SLOT_LEGACY_TABLE) {
                event.setCancelled(true);
                player.closeInventory();
                Bukkit.getScheduler().runTask(plugin, () ->
                    org.bukkit.inventory.MenuType.CRAFTING.builder()
                        .checkReachable(false)
                        .build(player)
                        .open()
                );
                return;
            }

            if (rawSlot == CustomCraftMenu.SLOT_MORE_CRAFTS) {
                event.setCancelled(true);
                player.closeInventory();
                Bukkit.getScheduler().runTask(plugin, () -> openCatalog(player, 0));
                return;
            }

            if (rawSlot == CustomCraftMenu.QUICK_CRAFT_SLOTS[0]
                    || rawSlot == CustomCraftMenu.QUICK_CRAFT_SLOTS[1]
                    || rawSlot == CustomCraftMenu.QUICK_CRAFT_SLOTS[2]) {
                event.setCancelled(true);
                Map<Integer, QuickCraftEntry> playerMap = quickCraftSlotsByPlayer.get(player.getUniqueId());
                if (playerMap != null && playerMap.containsKey(rawSlot)) {
                    executeQuickCraft(player, playerMap.get(rawSlot), event.isShiftClick());
                    updateQuickCraft(menu, player);
                }
                return;
            }

            if (rawSlot == CustomCraftMenu.SLOT_RESULT) {
                event.setCancelled(true);

                long now = System.currentTimeMillis();
                Long lastClick = clickCooldown.get(player.getUniqueId());
                if (lastClick != null && (now - lastClick) < 100) {
                    return;
                }
                clickCooldown.put(player.getUniqueId(), now);

                if (!event.isLeftClick()) {
                    return;
                }

                boolean bulk = event.isShiftClick();

                if (isValidTreecapicatorRecipe(topInv)) {
                    for (int slot : CustomCraftMenu.GRID_SLOTS) {
                        topInv.setItem(slot, null);
                    }
                    giveOrDrop(player, specialItemManager.createTreecapicator());
                    menu.setInvalidResult();
                    MessageUtil.sendSuccess(player, "Berhasil membuat Treecapicator!");
                    updateQuickCraft(menu, player);
                    return;
                }

                if (isValidGrapplingHookRecipe(topInv)) {
                    for (int slot : CustomCraftMenu.GRID_SLOTS) {
                        topInv.setItem(slot, null);
                    }
                    giveOrDrop(player, specialItemManager.createGrapplingHook());
                    menu.setInvalidResult();
                    MessageUtil.sendSuccess(player, "Berhasil membuat Grappling Hook!");
                    updateQuickCraft(menu, player);
                    return;
                }

                if (isValidLeafBroomRecipe(topInv)) {
                    for (int slot : CustomCraftMenu.GRID_SLOTS) {
                        topInv.setItem(slot, null);
                    }
                    giveOrDrop(player, specialItemManager.createLeafBroom());
                    menu.setInvalidResult();
                    MessageUtil.sendSuccess(player, "Berhasil membuat Leaf Broom!");
                    updateQuickCraft(menu, player);
                    return;
                }

                Recipe vanillaRecipe = findVanillaRecipe(topInv, player);
                if (vanillaRecipe != null) {
                    int timesToCraft = bulk ? getMaxCraftTimesFromGrid(topInv) : 1;
                    if (timesToCraft <= 0) return;

                    ItemStack singleResult = vanillaRecipe.getResult();
                    int totalAmount = singleResult.getAmount() * timesToCraft;

                    for (int slot : CustomCraftMenu.GRID_SLOTS) {
                        ItemStack item = topInv.getItem(slot);
                        if (item != null && !item.getType().isAir()) {
                            int remaining = item.getAmount() - timesToCraft;
                            if (remaining <= 0) {
                                topInv.setItem(slot, null);
                            } else {
                                item.setAmount(remaining);
                                topInv.setItem(slot, item);
                            }
                        }
                    }

                    giveAmount(player, singleResult, totalAmount);
                    updatePreview(menu, topInv, player);
                    updateQuickCraft(menu, player);
                }
                return;
            }

            if (!gridSlotSet.contains(rawSlot)) {
                event.setCancelled(true);
                return;
            }
        }

        Bukkit.getScheduler().runTask(plugin, () -> {
            updatePreview(menu, topInv, player);
            updateQuickCraft(menu, player);
        });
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
        Bukkit.getScheduler().runTask(plugin, () -> {
            updatePreview(menu, event.getInventory(), player);
            updateQuickCraft(menu, player);
        });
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

    private List<QuickCraftEntry> getAvailableRecipes(Inventory pInv) {
        List<QuickCraftEntry> available = new ArrayList<>();

        if (countMaterial(pInv, Material.DIAMOND_AXE) >= 1 && countMaterial(pInv, Material.JUNGLE_LOG) >= 512) {
            available.add(new QuickCraftEntry(
                    specialItemManager.createTreecapicator(),
                    Map.of(Material.DIAMOND_AXE, 1, Material.JUNGLE_LOG, 512),
                    true,
                    "1x diamond axe, 512x jungle log"
            ));
        }

        if (countMaterial(pInv, Material.STRING) >= 192 && countMaterial(pInv, Material.STICK) >= 2) {
            available.add(new QuickCraftEntry(
                    specialItemManager.createGrapplingHook(),
                    Map.of(Material.STRING, 192, Material.STICK, 2),
                    true,
                    "192x string, 2x stick"
            ));
        }

        if (countMaterial(pInv, Material.STICK) >= 2
                && countMaterial(pInv, Material.STRING) >= 128
                && countMaterial(pInv, Material.SUGAR_CANE) >= 192) {
            available.add(new QuickCraftEntry(
                    specialItemManager.createLeafBroom(),
                    Map.of(Material.STICK, 2, Material.STRING, 128, Material.SUGAR_CANE, 192),
                    true,
                    "2x stick, 128x string, 192x sugar cane"
            ));
        }

        for (QuickCraftEntry entry : cachedRecipes) {
            boolean enough = true;
            for (Map.Entry<Material, Integer> cost : entry.cost().entrySet()) {
                if (countMaterial(pInv, cost.getKey()) < cost.getValue()) {
                    enough = false;
                    break;
                }
            }
            if (enough) {
                available.add(entry);
            }
        }

        return available;
    }

    private void updateQuickCraft(CustomCraftMenu menu, Player player) {
        menu.clearQuickCraftSlots();
        Map<Integer, QuickCraftEntry> playerMap = new HashMap<>();

        List<QuickCraftEntry> available = getAvailableRecipes(player.getInventory());
        for (int i = 0; i < Math.min(available.size(), CustomCraftMenu.QUICK_CRAFT_SLOTS.length); i++) {
            int slot = CustomCraftMenu.QUICK_CRAFT_SLOTS[i];
            QuickCraftEntry entry = available.get(i);
            int maxCraft = calculateMaxCraftable(player.getInventory(), entry.cost());
            playerMap.put(slot, entry);
            menu.setQuickCraftSlot(slot, entry.result(), maxCraft, entry.cost());
        }
        quickCraftSlotsByPlayer.put(player.getUniqueId(), playerMap);
    }

    private int calculateMaxCraftable(Inventory inv, Map<Material, Integer> cost) {
        int maxTimes = Integer.MAX_VALUE;
        for (Map.Entry<Material, Integer> entry : cost.entrySet()) {
            maxTimes = Math.min(maxTimes, countMaterial(inv, entry.getKey()) / entry.getValue());
        }
        return maxTimes == Integer.MAX_VALUE ? 0 : maxTimes;
    }

    private void executeQuickCraft(Player player, QuickCraftEntry entry, boolean bulk) {
        Inventory pInv = player.getInventory();
        int maxTimes = Integer.MAX_VALUE;
        for (Map.Entry<Material, Integer> cost : entry.cost().entrySet()) {
            maxTimes = Math.min(maxTimes, countMaterial(pInv, cost.getKey()) / cost.getValue());
        }
        if (maxTimes <= 0) {
            return;
        }

        int times = (bulk && !entry.isTreecapicator()) ? maxTimes : 1;
        for (Map.Entry<Material, Integer> cost : entry.cost().entrySet()) {
            removeMaterial(pInv, cost.getKey(), cost.getValue() * times);
        }

        giveAmount(player, entry.result(), entry.result().getAmount() * times);
        if (entry.isTreecapicator()) {
            MessageUtil.sendSuccess(player, "Quick Craft berhasil: Treecapicator!");
        }
    }

    private int getMaxCraftTimesFromGrid(Inventory inv) {
        int min = Integer.MAX_VALUE;
        for (int slot : CustomCraftMenu.GRID_SLOTS) {
            ItemStack item = inv.getItem(slot);
            if (item != null && !item.getType().isAir()) {
                min = Math.min(min, item.getAmount());
            }
        }
        return min == Integer.MAX_VALUE ? 0 : min;
    }

    private void updatePreview(CustomCraftMenu menu, Inventory inv, Player player) {
        if (isValidTreecapicatorRecipe(inv)) {
            menu.setValidResult(specialItemManager.createTreecapicator());
            return;
        }
        if (isValidGrapplingHookRecipe(inv)) {
            menu.setValidResult(specialItemManager.createGrapplingHook());
            return;
        }
        if (isValidLeafBroomRecipe(inv)) {
            menu.setValidResult(specialItemManager.createLeafBroom());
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
            if (slot == CustomCraftMenu.SLOT_CENTER) continue;
            ItemStack item = inv.getItem(slot);
            if (item == null || item.getType() != Material.JUNGLE_LOG || item.getAmount() != 64) {
                return false;
            }
        }
        return true;
    }

    private boolean isValidGrapplingHookRecipe(Inventory inv) {
        int[] slots = CustomCraftMenu.GRID_SLOTS;

        return isItem(inv.getItem(slots[0]), Material.STRING, 64)
                && isItem(inv.getItem(slots[1]), Material.STRING, 64)
                && isEmpty(inv.getItem(slots[2]))
                && isItem(inv.getItem(slots[3]), Material.STRING, 64)
                && isItem(inv.getItem(slots[4]), Material.STICK, 1)
                && isEmpty(inv.getItem(slots[5]))
                && isEmpty(inv.getItem(slots[6]))
                && isEmpty(inv.getItem(slots[7]))
                && isItem(inv.getItem(slots[8]), Material.STICK, 1);
    }

    private boolean isValidLeafBroomRecipe(Inventory inv) {
        int[] slots = CustomCraftMenu.GRID_SLOTS;

        return isEmpty(inv.getItem(slots[0]))
                && isItem(inv.getItem(slots[1]), Material.STICK, 1)
                && isEmpty(inv.getItem(slots[2]))
                && isItem(inv.getItem(slots[3]), Material.STRING, 64)
                && isItem(inv.getItem(slots[4]), Material.STICK, 1)
                && isItem(inv.getItem(slots[5]), Material.STRING, 64)
                && isItem(inv.getItem(slots[6]), Material.SUGAR_CANE, 64)
                && isItem(inv.getItem(slots[7]), Material.SUGAR_CANE, 64)
                && isItem(inv.getItem(slots[8]), Material.SUGAR_CANE, 64);
    }

    private boolean isItem(ItemStack item, Material mat, int amount) {
        return item != null && item.getType() == mat && item.getAmount() == amount;
    }

    private boolean isEmpty(ItemStack item) {
        return item == null || item.getType().isAir();
    }

    private int countMaterial(Inventory inv, Material mat) {
        int total = 0;
        for (ItemStack item : inv.getContents()) {
            if (item != null && item.getType() == mat) {
                total += item.getAmount();
            }
        }
        return total;
    }

    private void removeMaterial(Inventory inv, Material mat, int amountToRemove) {
        int remaining = amountToRemove;
        for (int i = 0; i < inv.getSize() && remaining > 0; i++) {
            ItemStack item = inv.getItem(i);
            if (item != null && item.getType() == mat) {
                int take = Math.min(remaining, item.getAmount());
                item.setAmount(item.getAmount() - take);
                inv.setItem(i, item.getAmount() <= 0 ? null : item);
                remaining -= take;
            }
        }
    }

    private void giveAmount(Player player, ItemStack template, int totalAmount) {
        int maxStack = template.getMaxStackSize();
        int remaining = totalAmount;
        while (remaining > 0) {
            int stackSize = Math.min(remaining, maxStack);
            ItemStack give = template.clone();
            give.setAmount(stackSize);
            giveOrDrop(player, give);
            remaining -= stackSize;
        }
    }

    private void giveOrDrop(Player player, ItemStack item) {
        HashMap<Integer, ItemStack> leftover = player.getInventory().addItem(item);
        for (ItemStack drop : leftover.values()) {
            player.getWorld().dropItemNaturally(player.getLocation(), drop);
        }
    }
}
