package id.my.nurjavier1660.LNSMPPlugin.commands;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.NotNull;

import id.my.nurjavier1660.LNSMPPlugin.gui.MailMenu;
import id.my.nurjavier1660.LNSMPPlugin.managers.MailManager;
import id.my.nurjavier1660.LNSMPPlugin.managers.MailManager.CreateResult;
import id.my.nurjavier1660.LNSMPPlugin.managers.MailManager.MailEntry;
import id.my.nurjavier1660.LNSMPPlugin.utils.MessageUtil;
import io.papermc.paper.command.brigadier.BasicCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;

public class MailCommand implements BasicCommand {
    private static final String PERM_PLAYER = "lnsmpp.mail";
    private static final String PERM_ADMIN = "lnsmpp.admin.mail";

    private final JavaPlugin plugin;
    private final MailManager mailManager;

    public MailCommand(JavaPlugin plugin, MailManager mailManager) {
        this.plugin = plugin;
        this.mailManager = mailManager;
    }

    @Override
    public String permission() {
        return PERM_PLAYER;
    }

    @Override
    public void execute(@NotNull CommandSourceStack stack, @NotNull String[] args) {
        CommandSender sender = stack.getSender();

        if (args.length == 0) {
            if (!(sender instanceof Player player)) {
                MessageUtil.sendError(sender, "Console hanya bisa memakai /mail create atau /mail deleteall.");
                return;
            }
            player.openInventory(new MailMenu(plugin, mailManager, player, 1).getInventory());
            return;
        }

        String sub = args[0].toLowerCase();
        switch (sub) {
            case "read" -> {
                if (!(sender instanceof Player player)) return;
                if (args.length < 2) {
                    MessageUtil.sendWarn(player, "Penggunaan: /mail read <id>");
                    return;
                }
                MailEntry entry = mailManager.getMail(player.getUniqueId(), args[1]);
                if (entry == null) {
                    MessageUtil.sendError(player, "Mail '<yellow>" + args[1] + "</yellow>' tidak ditemukan.");
                    return;
                }
                mailManager.openMailBook(player, entry);
            }
            case "claim" -> {
                if (!(sender instanceof Player player)) return;
                if (args.length < 2) {
                    MessageUtil.sendWarn(player, "Penggunaan: /mail claim <id>");
                    return;
                }
                mailManager.claimMail(player, args[1]);
            }
            case "claimall" -> {
                if (!(sender instanceof Player player)) return;
                mailManager.claimAll(player);
            }
            case "delete" -> {
                if (!(sender instanceof Player player)) return;
                if (args.length < 2) {
                    MessageUtil.sendWarn(player, "Penggunaan: /mail delete <id>");
                    return;
                }
                MailEntry entry = mailManager.getMail(player.getUniqueId(), args[1]);
                if (entry == null) {
                    MessageUtil.sendError(player, "Mail '<yellow>" + args[1] + "</yellow>' tidak ditemukan.");
                    return;
                }
                boolean hasUnclaimed = entry.hasRewards() && !entry.claimed();
                if ((!entry.read() || hasUnclaimed) && mailManager.needsDeleteConfirmation(player.getUniqueId(), entry)) {
                    if (hasUnclaimed) {
                        MessageUtil.sendWarn(player, "<bold><red>PERINGATAN: Hadiah di mail ini BELUM DIAMBIL!</red></bold> Jalankan <yellow>/mail delete " + entry.id() + "</yellow> lagi dalam 5 detik untuk menghapus.");
                    } else {
                        MessageUtil.sendWarn(player, "Mail ini belum dibaca. Jalankan <yellow>/mail delete " + entry.id() + "</yellow> lagi dalam 5 detik untuk menghapus.");
                    }
                    return;
                }
                mailManager.deleteMail(player.getUniqueId(), entry.id());
                MessageUtil.sendSuccess(player, "Mail <yellow>" + entry.title() + "</yellow> berhasil dihapus.");
            }
            case "create" -> {
                if (!sender.hasPermission(PERM_ADMIN)) {
                    MessageUtil.sendError(sender, "Kamu tidak memiliki izin untuk membuat mail.");
                    return;
                }
                String draftName = args.length >= 2 ? args[1] : "default";
                CreateResult result = mailManager.createFromDraft(draftName, sender.getName());
                if (result.success()) {
                    MessageUtil.sendSuccess(sender, result.message());
                } else {
                    MessageUtil.sendError(sender, result.message());
                }
            }
            case "deleteall" -> {
                if (!sender.hasPermission(PERM_ADMIN)) {
                    MessageUtil.sendError(sender, "Kamu tidak memiliki izin untuk menghapus mail global.");
                    return;
                }
                if (args.length < 2) {
                    MessageUtil.sendWarn(sender, "Penggunaan: /mail deleteall <id>");
                    return;
                }
                int removed = mailManager.deleteAllById(args[1]);
                MessageUtil.sendSuccess(sender, "Mail '<yellow>" + args[1] + "</yellow>' telah dihapus dari <yellow>" + removed + "</yellow> pemain.");
            }
            default -> MessageUtil.sendWarn(sender, "Sub-command tidak dikenal. Gunakan: read, claim, claimall, delete.");
        }
    }

    @Override
    public @NotNull Collection<String> suggest(@NotNull CommandSourceStack stack, @NotNull String[] args) {
        CommandSender sender = stack.getSender();
        if (args.length <= 1) {
            String current = args.length == 1 ? args[0].toLowerCase() : "";
            List<String> subs = new ArrayList<>(List.of("read", "claim", "claimall", "delete"));
            if (sender.hasPermission(PERM_ADMIN)) {
                subs.add("create");
                subs.add("deleteall");
            }
            return subs.stream().filter(s -> s.startsWith(current)).toList();
        }
        if (args.length == 2 && args[0].equalsIgnoreCase("create") && sender.hasPermission(PERM_ADMIN)) {
            String current = args[1].toLowerCase();
            return mailManager.getDraftNames().stream().filter(s -> s.toLowerCase().startsWith(current)).toList();
        }
        if (args.length == 2 && sender instanceof Player player &&
                (args[0].equalsIgnoreCase("read") || args[0].equalsIgnoreCase("claim") || args[0].equalsIgnoreCase("delete"))) {
            String current = args[1].toLowerCase();
            return mailManager.getMails(player.getUniqueId()).stream()
                    .map(MailEntry::id)
                    .filter(id -> id.startsWith(current))
                    .toList();
        }
        return List.of();
    }
}
