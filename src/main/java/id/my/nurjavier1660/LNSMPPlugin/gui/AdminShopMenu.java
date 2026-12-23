package id.my.nurjavier1660.LNSMPPlugin.gui;

import java.util.UUID;
import java.util.List;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;
import org.jetbrains.annotations.NotNull;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;

public class AdminShopMenu implements InventoryHolder {
    public static final int SLOT_INFO = 4;
    public static final int SLOT_OPEN_CHEST = 19;
    public static final int SLOT_TRANSFER_OWNER = 22;
    public static final int SLOT_FORCE_DELETE = 25;

    private final Inventory inventory;
    private final Location signLocation;

    public AdminShopMenu(
            Location signLocation,
            UUID ownerId,
            String ownerName,
            String itemDisplay,
            int amount,
            String shopType,
            String formattedPrice,
            int stock,
            Location chestLocation
    ) {
        this.signLocation = signLocation;
        this.inventory = Bukkit.createInventory(
                this,
                36,
                Component.text("Admin Shop Panel", NamedTextColor.DARK_RED, TextDecoration.BOLD)
        );

        ItemStack filler = createItem(Material.LIGHT_BLUE_STAINED_GLASS_PANE, Component.text(" "), null);
        for (int i = 0; i < 36; i++) {
            inventory.setItem(i, filler);
        }

        String modeText = "B".equals(shopType) ? "Beli (B)" : "Jual (S)";
        String locText = chestLocation.getWorld().getName() + " ("
                + chestLocation.getBlockX() + ", "
                + chestLocation.getBlockY() + ", "
                + chestLocation.getBlockZ() + ")";

        ItemStack infoBook = createItem(
                Material.BOOK,
                Component.text("Informasi Lengkap Toko", NamedTextColor.AQUA, TextDecoration.BOLD),
                List.of(
                        Component.text("Pemilik: ", NamedTextColor.GRAY).append(Component.text(ownerName, NamedTextColor.WHITE)),
                        Component.text("UUID: ", NamedTextColor.GRAY).append(Component.text(ownerId.toString(), NamedTextColor.DARK_GRAY)),
                        Component.text("Mode: ", NamedTextColor.GRAY).append(Component.text(modeText, NamedTextColor.GOLD)),
                        Component.text("Item: ", NamedTextColor.GRAY).append(Component.text(amount + "x " + itemDisplay, NamedTextColor.YELLOW)),
                        Component.text("Harga: ", NamedTextColor.GRAY).append(Component.text(formattedPrice, NamedTextColor.GREEN)),
                        Component.text("Stok: ", NamedTextColor.GRAY).append(Component.text(String.valueOf(stock), stock >= amount ? NamedTextColor.WHITE : NamedTextColor.RED)),
                        Component.text("Lokasi: ", NamedTextColor.GRAY).append(Component.text(locText, NamedTextColor.GRAY))
                )
        );
        inventory.setItem(SLOT_INFO, infoBook);

        ItemStack chestBtn = createItem(
                Material.CHEST,
                Component.text("Buka Isi Chest", NamedTextColor.GREEN, TextDecoration.BOLD),
                List.of(
                        Component.text("Klik untuk membuka inventory", NamedTextColor.GRAY),
                        Component.text("peti toko ini secara langsung.", NamedTextColor.GRAY)
                )
        );
        inventory.setItem(SLOT_OPEN_CHEST, chestBtn);

        ItemStack headBtn = new ItemStack(Material.PLAYER_HEAD);
        SkullMeta skullMeta = (SkullMeta) headBtn.getItemMeta();
        if (skullMeta != null) {
            OfflinePlayer ownerOffline = Bukkit.getOfflinePlayer(ownerId);
            skullMeta.setOwningPlayer(ownerOffline);
            skullMeta.displayName(Component.text("Transfer Ownership", NamedTextColor.YELLOW, TextDecoration.BOLD)
                    .decoration(TextDecoration.ITALIC, false));
            skullMeta.lore(List.of(
                    Component.text("Pemilik saat ini: ", NamedTextColor.GRAY).append(Component.text(ownerName, NamedTextColor.WHITE))
                            .decoration(TextDecoration.ITALIC, false),
                    Component.text("Klik untuk memindahkan toko", NamedTextColor.GRAY)
                            .decoration(TextDecoration.ITALIC, false),
                    Component.text("ke pemain lain (input nama).", NamedTextColor.GRAY)
                            .decoration(TextDecoration.ITALIC, false)
            ));
            headBtn.setItemMeta(skullMeta);
        }
        inventory.setItem(SLOT_TRANSFER_OWNER, headBtn);

        ItemStack deleteBtn = createItem(
                Material.BEDROCK,
                Component.text("Hapus Paksa Toko", NamedTextColor.RED, TextDecoration.BOLD),
                List.of(
                        Component.text("Menghapus seluruh data toko", NamedTextColor.GRAY),
                        Component.text("dari sign ini secara permanen.", NamedTextColor.GRAY),
                        Component.text(" "),
                        Component.text("Shift + Klik Kiri untuk menghapus!", NamedTextColor.DARK_RED, TextDecoration.BOLD)
                )
        );
        inventory.setItem(SLOT_FORCE_DELETE, deleteBtn);
    }

    private ItemStack createItem(Material material, Component name, List<Component> lore) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        if (meta != null) {
            meta.displayName(name.decoration(TextDecoration.ITALIC, false));
            if (lore != null) {
                meta.lore(lore.stream()
                        .map(line -> line.decoration(TextDecoration.ITALIC, false))
                        .toList());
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
