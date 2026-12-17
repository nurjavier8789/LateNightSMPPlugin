package id.my.nurjavier1660.LNSMPPlugin.commands.economy;

import java.util.Collection;
import java.util.List;

import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import id.my.nurjavier1660.LNSMPPlugin.managers.EconomyManager;
import id.my.nurjavier1660.LNSMPPlugin.utils.MessageUtil;
import io.papermc.paper.command.brigadier.BasicCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;

public class PayCommand implements BasicCommand {
    private final EconomyManager economyManager;

    public PayCommand(EconomyManager economyManager) {
        this.economyManager = economyManager;
    }

    @Override
    public void execute(@NotNull CommandSourceStack stack, @NotNull String[] args) {
        CommandSender sender = stack.getSender();

        if (!(sender instanceof Player player)) {
            MessageUtil.sendWarn(sender, "Perintah ini hanya bisa digunakan oleh pemain.");
            return;
        }

        if (args.length < 2) {
            sender.sendMessage(
                Component.text("Gunakan: /pay <pemain> <jumlah>", NamedTextColor.YELLOW)
            );
            return;
        }

        Player target = Bukkit.getPlayerExact(args[0]);
        if (target == null) {
            sender.sendMessage(
                Component.text("Pemain '" + args[0] + "' sedang offline atau tidak ditemukan.", NamedTextColor.RED)
            );
            return;
        }

        if (target.getUniqueId().equals(player.getUniqueId())) {
            sender.sendMessage(
                Component.text("Kamu tidak bisa mengirim uang ke diri sendiri.", NamedTextColor.RED)
            );
            return;
        }

        long amount;
        try {
            amount = Long.parseLong(args[1]);
        } catch (NumberFormatException e) {
            sender.sendMessage(
                Component.text("Jumlah uang harus berupa angka bulat yang valid.", NamedTextColor.YELLOW)
            );
            return;
        }

        if (amount <= 0) {
            sender.sendMessage(
                Component.text("Jumlah transfer harus lebih dari Rp0.", NamedTextColor.RED)
            );
            return;
        }

        if (!economyManager.transfer(player.getUniqueId(), target.getUniqueId(), amount)) {
            sender.sendMessage(
                Component.text("Saldo kamu tidak mencukupi! Saldo saat ini: " + economyManager.getFormattedBalance(player.getUniqueId()), NamedTextColor.RED)
            );
            return;
        }

        String formatted = economyManager.formatRupiah(amount);
        sender.sendMessage(
                Component.text("Berhasil mengirim " + formatted + " ke " + target.getName() + ".", NamedTextColor.GREEN)
        );
        target.sendMessage(
                Component.text("Kamu menerima " + formatted + " dari " + player.getName() + ".", NamedTextColor.GREEN)
        );
    }

    @Override
    public @NotNull Collection<String> suggest(@NotNull CommandSourceStack stack, @NotNull String[] args) {
        CommandSender sender = stack.getSender();

        if (args.length <= 1) {
            String current = args.length == 1 ? args[0].toLowerCase() : "";
            return Bukkit.getOnlinePlayers().stream()
                    .map(Player::getName)
                    .filter(name -> !name.equalsIgnoreCase(sender.getName()))
                    .filter(name -> name.toLowerCase().startsWith(current))
                    .toList();
        }

        if (args.length == 2) {
            String current = args[1];
            return List.of("1000", "5000", "10000", "50000", "100000").stream()
                    .filter(s -> s.startsWith(current))
                    .toList();
        }

        return List.of();
    }
}
