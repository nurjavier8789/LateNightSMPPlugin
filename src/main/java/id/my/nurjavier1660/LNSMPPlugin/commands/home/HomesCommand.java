package id.my.nurjavier1660.LNSMPPlugin.commands.home;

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
import net.kyori.adventure.text.minimessage.MiniMessage;

public class HomesCommand implements BasicCommand {
    private static final String PERM_SELF = "lnsmpp.home";
    private static final String PERM_OTHERS = "lnsmpp.admin.home.others";
    private static final MiniMessage MM = MiniMessage.miniMessage();

    private final HomeManager homeManager;

    public HomesCommand(HomeManager homeManager) {
        this.homeManager = homeManager;
    }

    @Override
    public String permission() {
        return PERM_SELF;
    }

    @Override
    public void execute(@NotNull CommandSourceStack stack, @NotNull String[] args) {
        CommandSender sender = stack.getSender();

        UUID targetUuid;
        String targetName;
        boolean isSelf;

        if (args.length == 0) {
            if (!(sender instanceof Player player)) {
                MessageUtil.sendError(sender, "Console harus menyertakan nama pemain: /homes <pemain>");
                return;
            }
            targetUuid = player.getUniqueId();
            targetName = player.getName();
            isSelf = true;
        } else {
            if (!sender.hasPermission(PERM_OTHERS)) {
                MessageUtil.sendError(sender, "Kamu tidak memiliki izin untuk melihat home pemain lain.");
                return;
            }
            targetUuid = homeManager.resolveUuid(args[0]);
            if (targetUuid == null) {
                MessageUtil.sendError(sender, "Pemain '" + args[0] + "' tidak ditemukan.");
                return;
            }
            targetName = homeManager.getStoredName(targetUuid, args[0]);
            isSelf = false;
        }

        List<String> homes = homeManager.getHomeNames(targetUuid);
        if (homes.isEmpty()) {
            if (isSelf) {
                MessageUtil.sendWarn(sender, "Kamu belum memiliki home.");
            } else {
                MessageUtil.sendWarn(sender, targetName + " belum memiliki home.");
            }
            return;
        }

        String listText = String.join("</gray>, <yellow>", homes);
        if (isSelf) {
            sender.sendMessage(MM.deserialize(
                    "<aqua>Home kamu (<white>" + homes.size() + "</white>):</aqua> <yellow>" + listText + "</yellow>"
            ));
        } else {
            sender.sendMessage(MM.deserialize(
                    "<aqua>Home milik " + targetName + " (<white>" + homes.size() + "</white>):</aqua> <yellow>" + listText + "</yellow>"
            ));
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
