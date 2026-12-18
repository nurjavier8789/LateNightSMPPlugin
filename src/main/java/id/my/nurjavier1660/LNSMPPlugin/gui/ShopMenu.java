package id.my.nurjavier1660.LNSMPPlugin.gui;

import java.util.List;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.InventoryHolder;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;

public class ShopMenu implements InventoryHolder {
    public static final int SLOT_INFO = 4;
    public static final int SLOT_PRICE = 19;
    public static final int SLOT_ITEM = 21;
    public static final int SLOT_MODE = 23;
    public static final int SLOT_DELETE = 25;

    private final Inventory inventory;
    private final Location signLocation;

    public ShopMenu(Location signLocation, String ownerName, String itemName, int amount, String shopType, String formattedPrice, int stock) {
        this.signLocation = signLocation;
        this.inventory = Bukkit.createInventory(this, 36, Component.text("Control Panel Toko", NamedTextColor.DARK_GRAY));

        ItemStack filler = createItem(Material.LIGHT_BLUE_STAINED_GLASS_PANE, Component.text(" "), null);
        for (int i = 0; i < 36; i++) {
            inventory.setItem(i, filler);
        }

        String modeText = "B".equals(shopType) ? "Beli (Pemain membeli)" : "Jual (Pemain menjual)";
        ItemStack infoBook = createItem(
                Material.BOOK,
                Component.text("Informasi Toko", NamedTextColor.AQUA).decoration(TextDecoration.ITALIC, false),
                List.of(
                        Component.text("Pemilik: ", NamedTextColor.GRAY).append(Component.text(ownerName, NamedTextColor.WHITE)).decoration(TextDecoration.ITALIC, false),
                        Component.text("Item: ", NamedTextColor.GRAY).append(Component.text(amount + "x " + itemName, NamedTextColor.YELLOW)).decoration(TextDecoration.ITALIC, false),
                        Component.text("Mode: ", NamedTextColor.GRAY).append(Component.text(modeText, "B".equals(shopType) ? NamedTextColor.GREEN : NamedTextColor.GOLD)).decoration(TextDecoration.ITALIC, false),
                        Component.text("Harga: ", NamedTextColor.GRAY).append(Component.text(formattedPrice, NamedTextColor.GREEN)).decoration(TextDecoration.ITALIC, false),
                        Component.text("Stok: ", NamedTextColor.GRAY).append(Component.text(String.valueOf(stock), stock >= amount ? NamedTextColor.WHITE : NamedTextColor.RED)).decoration(TextDecoration.ITALIC, false)
                )
        );
        inventory.setItem(SLOT_INFO, infoBook);

        ItemStack priceBtn = createItem(
                Material.GOLD_INGOT,
                Component.text("Ganti Harga", NamedTextColor.GOLD).decoration(TextDecoration.ITALIC, false),
                List.of(
                        Component.text("Harga saat ini: ", NamedTextColor.GRAY).append(Component.text(formattedPrice, NamedTextColor.GREEN)).decoration(TextDecoration.ITALIC, false),
                        Component.text("Klik untuk memasukkan harga baru.", NamedTextColor.YELLOW).decoration(TextDecoration.ITALIC, false)
                )
        );
        inventory.setItem(SLOT_PRICE, priceBtn);

        ItemStack itemBtn = createItem(
                Material.CHEST,
                Component.text("Ganti Item & Jumlah", NamedTextColor.YELLOW).decoration(TextDecoration.ITALIC, false),
                List.of(
                        Component.text("Item saat ini: ", NamedTextColor.GRAY).append(Component.text(amount + "x " + itemName, NamedTextColor.WHITE)).decoration(TextDecoration.ITALIC, false),
                        Component.text("Klik Kiri: ", NamedTextColor.AQUA).append(Component.text("Ganti item", NamedTextColor.GRAY)).decoration(TextDecoration.ITALIC, false),
                        Component.text("Shift + Klik Kiri: ", NamedTextColor.GOLD).append(Component.text("Ganti jumlah item per transaksi", NamedTextColor.GRAY)).decoration(TextDecoration.ITALIC, false)
                )
        );
        inventory.setItem(SLOT_ITEM, itemBtn);

        ItemStack modeBtn = createItem(
                Material.HOPPER,
                Component.text("Ganti Mode (Buy/Sell)", NamedTextColor.GREEN).decoration(TextDecoration.ITALIC, false),
                List.of(
                        Component.text("Mode saat ini: ", NamedTextColor.GRAY).append(Component.text("B".equals(shopType) ? "Buy" : "Sell", NamedTextColor.WHITE)).decoration(TextDecoration.ITALIC, false),
                        Component.text("Klik untuk beralih antara Beli dan Jual.", NamedTextColor.YELLOW).decoration(TextDecoration.ITALIC, false)
                )
        );
        inventory.setItem(SLOT_MODE, modeBtn);

        ItemStack deleteBtn = createItem(
                Material.BARRIER,
                Component.text("Hapus Toko", NamedTextColor.RED).decoration(TextDecoration.ITALIC, false),
                List.of(
                        Component.text("Klik untuk menghapus data toko", NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false),
                        Component.text("dari sign ini.", NamedTextColor.GRAY).decoration(TextDecoration.ITALIC, false)
                )
        );
        inventory.setItem(SLOT_DELETE, deleteBtn);
    }

    private ItemStack createItem(Material material, Component name, List<Component> lore) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(name);
            if (lore != null) {
                meta.lore(lore);
            }
            item.setItemMeta(meta);
        }
        return item;
    }

    

    public Location getSignLocation() {
        return signLocation;
    }

    @Override
    public @NotNull Inventory getInventory() {
        return inventory;
    }
}
