package id.my.nurjavier1660.LNSMPPlugin.commands.home;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import id.my.nurjavier1660.LNSMPPlugin.managers.HomeManager;
import id.my.nurjavier1660.LNSMPPlugin.utils.MessageUtil;
import io.papermc.paper.command.brigadier.BasicCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;

public class HomeCommand implements BasicCommand {
    private static final String PERM_SELF = "lnsmpp.home";
    private static final String PERM_OTHERS = "lnsmpp.admin.home.others";

    private final HomeManager homeManager;

    public HomeCommand(HomeManager homeManager) {
        this.homeManager = homeManager;
    }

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
            String defaultHome = homeManager.getDefaultHomeName(player.getUniqueId());
            if (defaultHome == null) {
                MessageUtil.sendWarn(player, "Kamu belum memiliki home. Gunakan /sethome [nama] terlebih dahulu.");
                return;
            }
            teleportToHome(player, player.getUniqueId(), player.getName(), defaultHome, true);
            return;
        }

        if (args.length >= 2) {
            if (!player.hasPermission(PERM_OTHERS)) {
                MessageUtil.sendError(player, "Kamu tidak memiliki izin untuk teleport ke home pemain lain.");
                return;
            }
            UUID targetUuid = homeManager.resolveUuid(args[0]);
            if (targetUuid == null) {
                MessageUtil.sendError(player, "Pemain '" + args[0] + "' tidak ditemukan.");
                return;
            }
            String targetName = homeManager.getStoredName(targetUuid, args[0]);
            teleportToHome(player, targetUuid, targetName, args[1].toLowerCase(), false);
            return;
        }

        if (args[0].contains(":")) {
            if (!player.hasPermission(PERM_OTHERS)) {
                MessageUtil.sendError(player, "Kamu tidak memiliki izin untuk teleport ke home pemain lain.");
                return;
            }
            String[] split = args[0].split(":", 2);
            UUID targetUuid = homeManager.resolveUuid(split[0]);
            if (targetUuid == null) {
                MessageUtil.sendError(player, "Pemain '" + split[0] + "' tidak ditemukan.");
                return;
            }
            String targetName = homeManager.getStoredName(targetUuid, split[0]);
            String homeName = split[1].isEmpty() ? homeManager.getDefaultHomeName(targetUuid) : split[1].toLowerCase();
            if (homeName == null) {
                MessageUtil.sendWarn(player, targetName + " belum memiliki home.");
                return;
            }
            teleportToHome(player, targetUuid, targetName, homeName, false);
            return;
        }

        String homeName = args[0].toLowerCase();
        teleportToHome(player, player.getUniqueId(), player.getName(), homeName, true);
    }

    private void teleportToHome(Player player, UUID targetUuid, String targetName, String homeName, boolean isSelf) {
        Location loc = homeManager.getHome(targetUuid, homeName);
        if (loc == null) {
            if (isSelf) {
                MessageUtil.sendError(player, "Home " + homeName + " tidak ditemukan (atau world belum dimuat).");
            } else {
                MessageUtil.sendError(player, "Home " + homeName + " milik " + targetName + " tidak ditemukan.");
            }
            return;
        }

        player.teleport(loc);
        if (isSelf) {
            MessageUtil.sendSuccess(player, "Teleport ke home " + homeName + ".");
        } else {
            MessageUtil.sendSuccess(player, "Teleport ke home " + homeName + " milik " + targetName + ".");
        }
    }

    @Override
    public @NotNull Collection<String> suggest(@NotNull CommandSourceStack stack, @NotNull String[] args) {
        CommandSender sender = stack.getSender();
        if (!(sender instanceof Player player)) {
            return List.of();
        }

        if (args.length <= 1) {
            String current = args.length == 1 ? args[0].toLowerCase() : "";
            List<String> suggestions = new ArrayList<>();
            for (String home : homeManager.getHomeNames(player.getUniqueId())) {
                if (home.startsWith(current)) {
                    suggestions.add(home);
                }
            }
            if (player.hasPermission(PERM_OTHERS)) {
                for (Player online : Bukkit.getOnlinePlayers()) {
                    if (online.getName().toLowerCase().startsWith(current)) {
                        suggestions.add(online.getName());
                    }
                }
            }
            return suggestions;
        }

        if (args.length == 2 && player.hasPermission(PERM_OTHERS)) {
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
