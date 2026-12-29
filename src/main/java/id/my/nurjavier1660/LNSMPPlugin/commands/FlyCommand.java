package id.my.nurjavier1660.LNSMPPlugin.commands;

import java.util.Collection;
import java.util.List;

import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import id.my.nurjavier1660.LNSMPPlugin.managers.FlyManager;
import id.my.nurjavier1660.LNSMPPlugin.utils.MessageUtil;
import io.papermc.paper.command.brigadier.BasicCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;

public class FlyCommand implements BasicCommand {
    private static final String PERM_SELF = "lnsmpp.admin.fly";
    private static final String PERM_OTHERS = "lnsmpp.admin.fly.others";

    private final FlyManager flyManager;

    public FlyCommand(FlyManager flyManager) {
        this.flyManager = flyManager;
    }

    @Override
    public String permission() {
        return PERM_SELF;
    }

    @Override
    public void execute(@NotNull CommandSourceStack stack, @NotNull String[] args) {
        CommandSender sender = stack.getSender();

        if (args.length == 0) {
            if (!(sender instanceof Player player)) {
                MessageUtil.sendError(sender, "Console harus menyertakan nama pemain: /fly <pemain>");
                return;
            }
            toggleFly(player, sender, true);
            return;
        }

        if (!sender.hasPermission(PERM_OTHERS)) {
            MessageUtil.sendError(sender, "Kamu tidak memiliki izin untuk mengubah mode terbang pemain lain.");
            return;
        }

        Player target = Bukkit.getPlayerExact(args[0]);
        if (target == null) {
            MessageUtil.sendError(sender, "Pemain '" + args[0] + "' tidak ditemukan atau sedang offline.");
            return;
        }

        toggleFly(target, sender, target.equals(sender));
    }

    private void toggleFly(Player target, CommandSender sender, boolean isSelf) {
        boolean enable = flyManager.toggleFly(target);

        String status = enable ? "AKTIF" : "NONAKTIF";
        if (isSelf) {
            MessageUtil.sendWarn(target, "Mode Fly sekarang " + status + ".");
        } else {
            MessageUtil.sendWarn(sender, "Mode Fly untuk " + target.getName() + " sekarang " + status + ".");
            MessageUtil.sendWarn(target, "Mode Fly kamu telah diubah menjadi " + status + " oleh " + sender.getName() + ".");
        }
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
