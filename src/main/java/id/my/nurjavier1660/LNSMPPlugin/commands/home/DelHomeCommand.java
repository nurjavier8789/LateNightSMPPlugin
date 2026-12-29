package id.my.nurjavier1660.LNSMPPlugin.commands.home;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import id.my.nurjavier1660.LNSMPPlugin.managers.HomeManager;
import id.my.nurjavier1660.LNSMPPlugin.utils.MessageUtil;
import io.papermc.paper.command.brigadier.BasicCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;

public class DelHomeCommand implements BasicCommand {
    private static final String PERM_SELF = "lnsmpp.delhome";
    private static final String PERM_OTHERS = "lnsmpp.admin.home.others";

    private final HomeManager homeManager;

    public DelHomeCommand(HomeManager homeManager) {
        this.homeManager = homeManager;
    }

    @Override
    public String permission() {
        return PERM_SELF;
    }

    @Override
    public void execute(@NotNull CommandSourceStack stack, @NotNull String[] args) {
        CommandSender sender = stack.getSender();

        if (args.length == 0) {
            MessageUtil.sendWarn(sender, "Penggunaan: /delhome <nama_home>");
            return;
        }

        if (args.length >= 2) {
            if (!sender.hasPermission(PERM_OTHERS)) {
                MessageUtil.sendError(sender, "Kamu tidak memiliki izin untuk menghapus home pemain lain.");
                return;
            }
            UUID targetUuid = homeManager.resolveUuid(args[0]);
            if (targetUuid == null) {
                MessageUtil.sendError(sender, "Pemain '" + args[0] + "' tidak ditemukan.");
                return;
            }
            String targetName = homeManager.getStoredName(targetUuid, args[0]);
            String homeName = args[1].toLowerCase();
            if (homeManager.deleteHome(targetUuid, homeName)) {
                MessageUtil.sendSuccess(sender, "Home " + homeName + " milik " + targetName + " berhasil dihapus.");
            } else {
                MessageUtil.sendError(sender, "Home " + homeName + " milik " + targetName + " tidak ditemukan.");
            }
            return;
        }

        if (!(sender instanceof Player player)) {
            MessageUtil.sendError(sender, "Console harus menggunakan: /delhome <pemain> <nama_home>");
            return;
        }

        String homeName = args[0].toLowerCase();
        if (homeManager.deleteHome(player.getUniqueId(), homeName)) {
            MessageUtil.sendSuccess(player, "Home " + homeName + " berhasil dihapus.");
        } else {
            MessageUtil.sendError(player, "Home " + homeName + " tidak ditemukan.");
        }
    }

    @Override
    public @NotNull Collection<String> suggest(@NotNull CommandSourceStack stack, @NotNull String[] args) {
        CommandSender sender = stack.getSender();

        if (args.length <= 1) {
            String current = args.length == 1 ? args[0].toLowerCase() : "";
            List<String> suggestions = new ArrayList<>();
            if (sender instanceof Player player) {
                for (String home : homeManager.getHomeNames(player.getUniqueId())) {
                    if (home.startsWith(current)) {
                        suggestions.add(home);
                    }
                }
            }
            if (sender.hasPermission(PERM_OTHERS)) {
                for (Player online : Bukkit.getOnlinePlayers()) {
                    if (online.getName().toLowerCase().startsWith(current)) {
                        suggestions.add(online.getName());
                    }
                }
            }
            return suggestions;
        }

        if (args.length == 2 && sender.hasPermission(PERM_OTHERS)) {
            UUID targetUuid = homeManager.resolveUuid(args[0]);
            if (targetUuid != null) {
                String current = args[1].toLowerCase();
                return homeManager.getHomeNames(targetUuid).stream()
                        .filter(h -> h.startsWith(current))
                        .toList();
            }
        }

        return List.of();
    }
}
