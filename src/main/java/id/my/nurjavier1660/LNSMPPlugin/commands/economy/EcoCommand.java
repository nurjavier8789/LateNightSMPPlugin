package id.my.nurjavier1660.LNSMPPlugin.commands.economy;

import java.util.Collection;
import java.util.List;

import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import id.my.nurjavier1660.LNSMPPlugin.managers.EconomyManager;
import id.my.nurjavier1660.LNSMPPlugin.utils.MessageUtil;
import io.papermc.paper.command.brigadier.BasicCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;

public class EcoCommand implements BasicCommand {
    private final EconomyManager economyManager;

    public EcoCommand(EconomyManager economyManager) {
        this.economyManager = economyManager;
    }

    @Override
    public boolean canUse(@NotNull CommandSender sender) {
        return sender.hasPermission("lnsmpp.admin.eco");
    }

    @Override
    public void execute(@NotNull CommandSourceStack stack, @NotNull String[] args) {
        CommandSender sender = stack.getSender();

        if (!sender.hasPermission("lnsmpp.admin.eco")) {
            MessageUtil.sendError(sender, "Kamu tidak memiliki izin untuk perintah ini.");
            return;
        }

        if (args.length < 3) {
            MessageUtil.sendWarn(sender, "Gunakan: /eco <give|take|set> <pemain> <jumlah>");
            return;
        }

        String action = args[0].toLowerCase();
        String targetName = args[1];

        Player onlineTarget = Bukkit.getPlayerExact(targetName);
        OfflinePlayer target = onlineTarget != null ? onlineTarget : Bukkit.getOfflinePlayerIfCached(targetName);

        if (target == null) {
            MessageUtil.sendError(sender, "Pemain '" + targetName + "' tidak ditemukan.");
            return;
        }

        long amount;
        try {
            amount = Long.parseLong(args[2]);
        } catch (NumberFormatException e) {
            MessageUtil.sendError(sender, "Jumlah uang harus berupa angka bulat.");
            return;
        }

        if (amount < 0 || (!action.equals("set") && amount == 0)) {
            MessageUtil.sendError(sender, "Jumlah uang tidak valid.");
            return;
        }

        String displayName = target.getName() != null ? target.getName() : targetName;
        String formatted = economyManager.formatRupiah(amount);

        switch (action) {
            case "give" -> {
                economyManager.addBalance(target.getUniqueId(), amount);
                MessageUtil.sendSuccess(sender, "Menambahkan " + formatted + " ke saldo " + displayName + ".");
            }
            case "take" -> {
                if (!economyManager.removeBalance(target.getUniqueId(), amount)) {
                    MessageUtil.sendError(sender, "Saldo " + displayName + " tidak cukup untuk dikurangi " + formatted + ".");
                    return;
                }
                MessageUtil.sendSuccess(sender, "Mengurangi " + formatted + " dari saldo " + displayName + ".");
            }
            case "set" -> {
                economyManager.setBalance(target.getUniqueId(), amount);
                MessageUtil.sendSuccess(sender, "Mengatur saldo " + displayName + " menjadi " + formatted + ".");
            }
            default -> MessageUtil.sendError(sender, "Aksi tidak dikenal. Gunakan: give, take, atau set.");
        }
    }

    @Override
    public @NotNull Collection<String> suggest(@NotNull CommandSourceStack stack, @NotNull String[] args) {
        if (!stack.getSender().hasPermission("lnsmpp.admin.eco")) {
            return List.of();
        }

        if (args.length <= 1) {
            String current = args.length == 1 ? args[0].toLowerCase() : "";
            return List.of("give", "take", "set").stream()
                    .filter(s -> s.startsWith(current))
                    .toList();
        }

        if (args.length == 2) {
            String current = args[1].toLowerCase();
            return Bukkit.getOnlinePlayers().stream()
                    .map(Player::getName)
                    .filter(name -> name.toLowerCase().startsWith(current))
                    .toList();
        }

        if (args.length == 3) {
            String current = args[2];
            return List.of("1000", "10000", "50000", "100000").stream()
                    .filter(s -> s.startsWith(current))
                    .toList();
        }

        return List.of();
    }
}
