package id.my.nurjavier1660.LNSMPPlugin.gui;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.jetbrains.annotations.NotNull;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;

public class QuickCraftCatalogMenu implements InventoryHolder {
    public static final int[] RECIPE_SLOTS = {
            10, 11, 12, 13, 14, 15, 16,
            19, 20, 21, 22, 23, 24, 25,
            28, 29, 30, 31, 32, 33, 34,
            37, 38, 39, 40, 41, 42, 43
    };
    public static final int ITEMS_PER_PAGE = RECIPE_SLOTS.length; // 28 resep per halaman

    public static final int SLOT_PREV = 45;
    public static final int SLOT_BACK = 49;
    public static final int SLOT_NEXT = 53;

    private final Inventory inventory;
    private final int page;

    public QuickCraftCatalogMenu(int page, int totalPages) {
        this.page = page;
        this.inventory = Bukkit.createInventory(
                this,
                54,
                Component.text("Quick Crafting", NamedTextColor.DARK_GRAY)
        );

        ItemStack filler = createItem(Material.GRAY_STAINED_GLASS_PANE, Component.text(" "), null);
        for (int i = 0; i < 54; i++) {
            inventory.setItem(i, filler);
        }

        for (int slot : RECIPE_SLOTS) {
            inventory.setItem(slot, null);
        }

        if (page > 0) {
            inventory.setItem(SLOT_PREV, createItem(
                    Material.ARROW,
                    Component.text("Halaman Sebelumnya", NamedTextColor.GREEN),
                    List.of(Component.text("Ke halaman " + page, NamedTextColor.GRAY))
            ));
        }

        inventory.setItem(SLOT_BACK, createItem(
                Material.CRAFTING_TABLE,
                Component.text("Kembali ke Craft Item", NamedTextColor.GREEN),
                List.of(Component.text("Klik untuk kembali ke meja crafting.", NamedTextColor.GRAY))
        ));

        if (page + 1 < totalPages) {
            inventory.setItem(SLOT_NEXT, createItem(
                    Material.ARROW,
                    Component.text("Halaman Berikutnya", NamedTextColor.GREEN),
                    List.of(Component.text("Ke halaman " + (page + 2), NamedTextColor.GRAY))
            ));
        }
    }

    public void setRecipeItem(int gridIndex, ItemStack result, int craftableCount, Map<Material, Integer> cost) {
        if (gridIndex < 0 || gridIndex >= RECIPE_SLOTS.length) {
            return;
        }
        inventory.setItem(RECIPE_SLOTS[gridIndex], buildQuickCraftLoreItem(result, craftableCount, cost));
    }

    public static ItemStack buildQuickCraftLoreItem(ItemStack baseItem, int craftableCount, Map<Material, Integer> cost) {
        ItemStack preview = baseItem.clone();
        ItemMeta meta = preview.getItemMeta();
        if (meta != null) {
            List<Component> lore = meta.lore() != null ? new ArrayList<>(meta.lore()) : new ArrayList<>();
            lore.add(Component.text(" "));
            lore.add(Component.text("─────────────────────", NamedTextColor.DARK_GRAY, TextDecoration.STRIKETHROUGH)
                    .decoration(TextDecoration.ITALIC, false));
            lore.add(Component.text("Item dapat dibuat: ", NamedTextColor.BLUE)
                    .append(Component.text(craftableCount + "x", NamedTextColor.AQUA))
                    .decoration(TextDecoration.ITALIC, false));
            lore.add(Component.text("Bahan:", NamedTextColor.BLUE)
                    .decoration(TextDecoration.ITALIC, false));

            for (Map.Entry<Material, Integer> entry : cost.entrySet()) {
                String matName = formatMaterialName(entry.getKey());
                lore.add(Component.text(entry.getValue() + "x " + matName, NamedTextColor.GRAY)
                        .decoration(TextDecoration.ITALIC, false));
            }

            lore.add(Component.text(" "));
            lore.add(Component.text("Klik untuk membuat!", NamedTextColor.YELLOW)
                    .decoration(TextDecoration.ITALIC, false));
            meta.lore(lore);
            preview.setItemMeta(meta);
        }
        return preview;
    }

    private static String formatMaterialName(Material mat) {
        String[] words = mat.name().toLowerCase().split("_");
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < words.length; i++) {
            if (!words[i].isEmpty()) {
                sb.append(Character.toUpperCase(words[i].charAt(0))).append(words[i].substring(1));
                if (i < words.length - 1) sb.append(" ");
            }
        }
        return sb.toString();
    }

    private ItemStack createItem(Material mat, Component name, List<Component> lore) {
        ItemStack item = new ItemStack(mat);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(name.decoration(TextDecoration.ITALIC, false));
            if (lore != null) {
                meta.lore(lore.stream().map(c -> c.decoration(TextDecoration.ITALIC, false)).toList());
            }
            item.setItemMeta(meta);
        }
        return item;
    }

    public int getPage() {
        return page;
    }

    @Override
    public @NotNull Inventory getInventory() {
        return inventory;
    }
}
