package id.my.nurjavier1660.LNSMPPlugin.gui;

import java.util.List;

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

public class CustomCraftMenu implements InventoryHolder {
    public static final int[] GRID_SLOTS = {
            10, 11, 12,
            19, 20, 21,
            28, 29, 30
    };
    public static final int[] QUICK_CRAFT_SLOTS = {16, 25, 34};
    public static final int SLOT_CENTER = 20;
    public static final int SLOT_RESULT = 23;
    public static final int SLOT_CLOSE = 49;
    public static final int SLOT_LEGACY_TABLE = 45;
    public static final int SLOT_MORE_CRAFTS = 26;

    private final Inventory inventory;

    public CustomCraftMenu() {
        this.inventory = Bukkit.createInventory(
                this,
                54,
                Component.text("Craft Item", NamedTextColor.DARK_GRAY)
        );

        ItemStack filler = createItem(Material.BLACK_STAINED_GLASS_PANE, Component.text(" "), null);
        for (int i = 0; i < 45; i++) {
            inventory.setItem(i, filler);
        }

        for (int slot : GRID_SLOTS) {
            inventory.setItem(slot, null);
        }

        clearQuickCraftSlots();

        ItemStack crafterBtn = createItem(
                Material.CRAFTER,
                Component.text("Lihat Semua Resep", NamedTextColor.AQUA),
                List.of(
                        Component.text("Klik untuk melihat daftar lengkap", NamedTextColor.GRAY),
                        Component.text("semua item yang bisa di-craft dari", NamedTextColor.GRAY),
                        Component.text("bahan di inventory kamu.", NamedTextColor.GRAY)
                )
        );
        inventory.setItem(SLOT_MORE_CRAFTS, crafterBtn);

        ItemStack redFiller = createItem(Material.RED_STAINED_GLASS_PANE, Component.text(" "), null);
        for (int i = 45; i < 54; i++) {
            inventory.setItem(i, redFiller);
        }

        ItemStack legacyBtn = createItem(
                Material.CRAFTING_TABLE,
                Component.text("Legacy Crafting Table", NamedTextColor.GOLD),
                List.of(
                        Component.text("Klik untuk membuka tampilan", NamedTextColor.GRAY),
                        Component.text("Crafting Table vanilla biasa.", NamedTextColor.GRAY)
                )
        );
        inventory.setItem(SLOT_LEGACY_TABLE, legacyBtn);

        ItemStack closeBtn = createItem(
                Material.BARRIER,
                Component.text("Close", NamedTextColor.RED),
                List.of(Component.text("Klik untuk menutup menu.", NamedTextColor.GRAY))
        );
        inventory.setItem(SLOT_CLOSE, closeBtn);

        setInvalidResult();
    }

    public void setInvalidResult() {
        ItemStack barrier = createItem(
                Material.BARRIER,
                Component.text("Resep Diperlukan", NamedTextColor.RED),
                List.of(
                        Component.text("Letakkan item di sebelah kiri untuk", NamedTextColor.GRAY),
                        Component.text("membentuk crafting yang valid!", NamedTextColor.GRAY)
                )
        );
        inventory.setItem(SLOT_RESULT, barrier);
    }

    public void setValidResult(ItemStack resultPreview) {
        ItemStack preview = resultPreview.clone();
        ItemMeta meta = preview.getItemMeta();
        if (meta != null) {
            List<Component> lore = meta.lore() != null ? new java.util.ArrayList<>(meta.lore()) : new java.util.ArrayList<>();
            lore.add(Component.text(" "));
            lore.add(Component.text("Klik untuk melakukan Craft!", NamedTextColor.YELLOW)
                    .decoration(TextDecoration.ITALIC, false));
            meta.lore(lore);
            preview.setItemMeta(meta);
        }
        inventory.setItem(SLOT_RESULT, preview);
    }

    public void clearQuickCraftSlots() {
        ItemStack whiteGlass = createItem(
                Material.WHITE_STAINED_GLASS_PANE,
                Component.text("Quick Crafting Slot", NamedTextColor.WHITE),
                List.of(Component.text("Otomatis menampilkan resep yang bisa dibuat.", NamedTextColor.GRAY))
        );
        for (int slot : QUICK_CRAFT_SLOTS) {
            inventory.setItem(slot, whiteGlass);
        }
    }

    public void setQuickCraftSlot(int slot, ItemStack previewItem, int craftableCount, java.util.Map<Material, Integer> cost) {
        inventory.setItem(slot, QuickCraftCatalogMenu.buildQuickCraftLoreItem(previewItem, craftableCount, cost));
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

    @Override
    public @NotNull Inventory getInventory() {
        return inventory;
    }
}
