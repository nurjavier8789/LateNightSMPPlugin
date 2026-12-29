package id.my.nurjavier1660.LNSMPPlugin.commands;

import java.util.Collection;
import java.util.List;

import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import id.my.nurjavier1660.LNSMPPlugin.utils.MessageUtil;
import io.papermc.paper.command.brigadier.BasicCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;

public class EnderChestCommand implements BasicCommand {
    private static final String PERM_SELF = "lnsmpp.enderchest";
    private static final String PERM_OTHERS = "lnsmpp.admin.enderchest.others";

    @Override
    public String permission() {
        return PERM_SELF;
    }

    @Override
    public void execute(@NotNull CommandSourceStack stack, @NotNull String[] args) {
        CommandSender sender = stack.getSender();
        if (!(sender instanceof Player player)) {
            MessageUtil.sendError(sender, "Perintah ini hanya bisa digunakan oleh pemain.");
            return;
        }

        if (args.length == 0) {
            player.openInventory(player.getEnderChest());
            return;
        }

        if (!player.hasPermission(PERM_OTHERS)) {
            MessageUtil.sendError(player, "Kamu tidak memiliki izin untuk melihat Ender Chest pemain lain.");
            return;
        }

        Player target = Bukkit.getPlayerExact(args[0]);
        if (target == null) {
            MessageUtil.sendError(player, "Pemain '" + args[0] + "' tidak ditemukan atau sedang offline.");
            return;
        }

        player.openInventory(target.getEnderChest());
        MessageUtil.sendSuccess(player, "Membuka Ender Chest milik " + target.getName() + ".");
    }

    @Override
    public @NotNull Collection<String> suggest(@NotNull CommandSourceStack stack, @NotNull String[] args) {
        CommandSender sender = stack.getSender();
        if (args.length <= 1 && sender.hasPermission(PERM_OTHERS)) {
            String current = args.length == 1 ? args[0].toLowerCase() : "";
            return Bukkit.getOnlinePlayers().stream()
                    .map(Player::getName)
                    .filter(name -> name.toLowerCase().startsWith(current))
                    .toList();
        }
        return List.of();
    }
}
