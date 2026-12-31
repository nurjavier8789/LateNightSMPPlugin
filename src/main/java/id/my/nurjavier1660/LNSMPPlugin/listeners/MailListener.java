package id.my.nurjavier1660.LNSMPPlugin.listeners;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

import id.my.nurjavier1660.LNSMPPlugin.gui.MailMenu;
import id.my.nurjavier1660.LNSMPPlugin.managers.MailManager;
import id.my.nurjavier1660.LNSMPPlugin.managers.MailManager.MailEntry;
import id.my.nurjavier1660.LNSMPPlugin.utils.MessageUtil;

public class MailListener implements Listener {
    private final JavaPlugin plugin;
    private final MailManager mailManager;

    public MailListener(JavaPlugin plugin, MailManager mailManager) {
        this.plugin = plugin;
        this.mailManager = mailManager;
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        int unread = mailManager.countUnreadOrUnclaimed(player.getUniqueId());
        if (unread > 0) {
            MessageUtil.sendWarn(player, "Kamu memiliki <gold>" + unread + "</gold> pesan baru/hadiah yang belum diklaim!\nKetik <gold>/mail</gold> untuk mengecek.");
        }
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getInventory().getHolder() instanceof MailMenu gui)) return;
        event.setCancelled(true);

        if (!(event.getWhoClicked() instanceof Player player)) return;
        int slot = event.getRawSlot();
        if (slot < 0 || slot >= 54) return;

        if (slot == MailMenu.SLOT_CLOSE) {
            player.closeInventory();
            return;
        }
        if (slot == MailMenu.SLOT_PREV) {
            player.openInventory(new MailMenu(plugin, mailManager, player, gui.getPage() - 1).getInventory());
            return;
        }
        if (slot == MailMenu.SLOT_NEXT) {
            player.openInventory(new MailMenu(plugin, mailManager, player, gui.getPage() + 1).getInventory());
            return;
        }
        if (slot == MailMenu.SLOT_CLAIM_ALL) {
            mailManager.claimAll(player);
            player.openInventory(new MailMenu(plugin, mailManager, player, gui.getPage()).getInventory());
            return;
        }

        ItemStack clicked = event.getCurrentItem();
        if (clicked == null || !clicked.hasItemMeta()) return;
        String mailId = clicked.getItemMeta().getPersistentDataContainer().get(gui.getMailIdKey(), PersistentDataType.STRING);
        if (mailId == null) return;

        MailEntry entry = mailManager.getMail(player.getUniqueId(), mailId);
        if (entry == null) {
            player.openInventory(new MailMenu(plugin, mailManager, player, gui.getPage()).getInventory());
            return;
        }

        if (event.getClick() == ClickType.SHIFT_RIGHT) {
            boolean hasUnclaimed = entry.hasRewards() && !entry.claimed();
            if ((!entry.read() || hasUnclaimed) && mailManager.needsDeleteConfirmation(player.getUniqueId(), entry)) {
                if (hasUnclaimed) {
                    MessageUtil.sendWarn(player, "<bold><red>PERINGATAN: Hadiah di mail ini BELUM DIAMBIL!</red></bold>\nTekan <yellow>Shift + Klik Kanan</yellow> lagi dalam 5 detik untuk tetap menghapus.");
                } else {
                    MessageUtil.sendWarn(player, "Mail ini belum dibaca.\nTekan <yellow>Shift + Klik Kanan</yellow> lagi dalam 5 detik untuk tetap menghapus.");
                }
                return;
            }

            if (mailManager.deleteMail(player.getUniqueId(), entry.id())) {
                MessageUtil.sendSuccess(player, "Mail <yellow>" + entry.title() + "</yellow> telah dihapus.");
            }
            player.openInventory(new MailMenu(plugin, mailManager, player, gui.getPage()).getInventory());
            return;
        }

        player.closeInventory();
        mailManager.openMailBook(player, entry);
    }
}
