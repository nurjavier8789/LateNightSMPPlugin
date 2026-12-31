package id.my.nurjavier1660.LNSMPPlugin.gui;

import java.util.ArrayList;
import java.util.List;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.NotNull;

import id.my.nurjavier1660.LNSMPPlugin.managers.MailManager;
import id.my.nurjavier1660.LNSMPPlugin.managers.MailManager.MailEntry;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;

public class MailMenu implements InventoryHolder {
    public static final int SLOT_CLAIM_ALL = 4;
    public static final int SLOT_PREV = 39;
    public static final int SLOT_CLOSE = 40;
    public static final int SLOT_NEXT = 41;

    private static final int[] MAIL_SLOTS = {
            10, 11, 12, 13, 14, 15, 16,
            19, 20, 21, 22, 23, 24, 25,
            28, 29, 30, 31, 32, 33, 34
    };

    private final Inventory inventory;
    private final int page;
    private final int maxPage;
    private final NamespacedKey mailIdKey;

    public MailMenu(JavaPlugin plugin, MailManager mailManager, Player player, int requestedPage) {
        this.mailIdKey = new NamespacedKey(plugin, "mail_id");
        List<MailEntry> mails = mailManager.getMails(player.getUniqueId());
        this.maxPage = Math.max(1, (int) Math.ceil(mails.size() / (double) MAIL_SLOTS.length));
        this.page = Math.max(1, Math.min(requestedPage, maxPage));
        this.inventory = Bukkit.createInventory(this, 45, Component.text("Mail"));

        build(mails);
    }

    private void build(List<MailEntry> mails) {
        ItemStack filler = createButton(Material.BLACK_STAINED_GLASS_PANE, " ", NamedTextColor.BLACK);
        for (int i = 0; i < 45; i++) {
            inventory.setItem(i, filler);
        }

        for (int slot : MAIL_SLOTS) {
            inventory.setItem(slot, null);
        }

        ItemStack chest = new ItemStack(Material.CHEST);
        ItemMeta cMeta = chest.getItemMeta();
        cMeta.displayName(Component.text("Klaim Semua Hadiah", NamedTextColor.GOLD, TextDecoration.BOLD)
                .decoration(TextDecoration.ITALIC, false));
        cMeta.lore(List.of(Component.text("Klik untuk mengambil semua hadiah mail.", NamedTextColor.GRAY)
                .decoration(TextDecoration.ITALIC, false)));
        chest.setItemMeta(cMeta);
        inventory.setItem(SLOT_CLAIM_ALL, chest);

        int startIndex = (page - 1) * MAIL_SLOTS.length;
        for (int i = 0; i < MAIL_SLOTS.length; i++) {
            int dataIndex = startIndex + i;
            if (dataIndex >= mails.size()) break;

            MailEntry entry = mails.get(dataIndex);
            Material mat = entry.read() ? Material.BOOK : Material.WRITTEN_BOOK;
            ItemStack item = new ItemStack(mat);
            ItemMeta meta = item.getItemMeta();

            Component name = Component.text(entry.title(), entry.read() ? NamedTextColor.WHITE : NamedTextColor.YELLOW)
                    .decoration(TextDecoration.BOLD, !entry.read())
                    .decoration(TextDecoration.ITALIC, false);
            meta.displayName(name);

            List<Component> lore = new ArrayList<>();
            lore.add(Component.text(" "));
            lore.add(Component.text("Pengirim: ", NamedTextColor.GRAY)
                    .append(Component.text(entry.sender(), NamedTextColor.WHITE))
                    .decoration(TextDecoration.ITALIC, false));
            lore.add(Component.text("Tanggal: ", NamedTextColor.GRAY)
                    .append(Component.text(entry.date(), NamedTextColor.WHITE))
                    .decoration(TextDecoration.ITALIC, false));
            if (entry.hasRewards()) {
                lore.add(Component.text("Hadiah: ", NamedTextColor.GRAY)
                        .append(Component.text(entry.claimed() ? "Sudah diklaim" : "Belum diklaim",
                                entry.claimed() ? NamedTextColor.GREEN : NamedTextColor.GOLD))
                        .decoration(TextDecoration.ITALIC, false));
            }
            lore.add(Component.text(" "));
            lore.add(Component.text("[Klik Kiri] Baca pesan", NamedTextColor.AQUA).decoration(TextDecoration.ITALIC, false));
            lore.add(Component.text("[Shift + Klik Kanan] Hapus pesan", NamedTextColor.RED).decoration(TextDecoration.ITALIC, false));

            meta.lore(lore);
            meta.getPersistentDataContainer().set(mailIdKey, PersistentDataType.STRING, entry.id());
            item.setItemMeta(meta);
            inventory.setItem(MAIL_SLOTS[i], item);
        }

        if (page > 1) {
            inventory.setItem(SLOT_PREV, createButton(Material.ARROW, "Halaman Sebelumnya", NamedTextColor.YELLOW));
        }
        inventory.setItem(SLOT_CLOSE, createButton(Material.BARRIER, "Tutup", NamedTextColor.RED));
        if (page < maxPage) {
            inventory.setItem(SLOT_NEXT, createButton(Material.ARROW, "Halaman Berikutnya", NamedTextColor.YELLOW));
        }
    }

    private ItemStack createButton(Material material, String label, NamedTextColor color) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(Component.text(label, color).decoration(TextDecoration.ITALIC, false));
        item.setItemMeta(meta);
        return item;
    }

    public int getPage() { return page; }
    public NamespacedKey getMailIdKey() { return mailIdKey; }

    @Override
    public @NotNull Inventory getInventory() { return inventory; }
}
