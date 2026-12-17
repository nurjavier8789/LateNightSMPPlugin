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
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;

public class BalanceCommand implements BasicCommand {
    private final EconomyManager economyManager;

    public BalanceCommand(EconomyManager economyManager) {
        this.economyManager = economyManager;
    }

    @Override
    public void execute(@NotNull CommandSourceStack stack, @NotNull String[] args) {
        CommandSender sender = stack.getSender();

        if (args.length == 0) {
            if (sender instanceof Player player) {
                String formatted = economyManager.getFormattedBalance(player.getUniqueId());
                sender.sendMessage(
                    Component.text("Balance: ", NamedTextColor.GREEN).append(Component.text(formatted, NamedTextColor.RED))
                );
            } else {
                MessageUtil.sendWarn(sender, "Gunakan dari konsol: /balance <pemain>");
            }
            return;
        }

        String targetName = args[0];
        Player onlineTarget = Bukkit.getPlayerExact(targetName);
        OfflinePlayer target = onlineTarget != null ? onlineTarget : Bukkit.getOfflinePlayerIfCached(targetName);

        if (target == null) {
            sender.sendMessage(
                Component.text("Pemain '" + targetName + "' tidak ditemukan.", NamedTextColor.RED)
            );
            return;
        }

        String formatted = economyManager.getFormattedBalance(target.getUniqueId());
        sender.sendMessage(
            Component.text("Saldo " + (target.getName() != null ? target.getName() : targetName) + ": ", NamedTextColor.GREEN).append(Component.text(formatted, NamedTextColor.RED))
        );
    }

    @Override
    public @NotNull Collection<String> suggest(@NotNull CommandSourceStack stack, @NotNull String[] args) {
        if (args.length <= 1) {
            String current = args.length == 1 ? args[0].toLowerCase() : "";
            return Bukkit.getOnlinePlayers().stream()
                    .map(Player::getName)
                    .filter(name -> name.toLowerCase().startsWith(current))
                    .toList();
        }
        return List.of();
    }
}
