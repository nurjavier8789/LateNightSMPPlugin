package id.my.nurjavier1660.LNSMPPlugin.commands;

import java.util.List;
import java.util.ArrayList;
import java.util.Collection;

import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.command.CommandSender;
import org.jetbrains.annotations.NotNull;

import io.papermc.paper.command.brigadier.BasicCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;

import id.my.nurjavier1660.LNSMPPlugin.utils.MessageUtil;
import id.my.nurjavier1660.LNSMPPlugin.managers.RoleManager;

public class RoleCommand implements BasicCommand {
    private final RoleManager roleManager;

    public RoleCommand(RoleManager roleManager) {
        this.roleManager = roleManager;
    }

    @Override
    public boolean canUse(@NotNull CommandSender sender) {
        return sender.hasPermission("lnsmpp.admin.manage_role");
    }

    @Override
    public void execute(@NotNull CommandSourceStack stack, @NotNull String[] args) {
        CommandSender sender = stack.getSender();

        if (!sender.hasPermission("lnsmpp.admin.manage_role")) {
            MessageUtil.sendError(sender, "Kamu tidak memiliki izin untuk perintah ini.");
            return;
        }

        if (args.length == 0) {
            MessageUtil.sendWarn(sender, "Gunakan: /role <set|check|reload>");
            return;
        }

        switch (args[0].toLowerCase()) {
            case "reload" -> {
                if (!sender.hasPermission("lnsmpp.admin.manage_role.reload")) {
                    MessageUtil.sendError(sender, "Kamu tidak memiliki izin untuk perintah ini.");
                    return;
                }
                roleManager.reload();
                MessageUtil.sendSuccess(sender, "Konfigurasi roles.yml dan players.yml berhasil dimuat ulang!");
            }
            case "check" -> {
                if (!sender.hasPermission("lnsmpp.admin.manage_role.check")) {
                    MessageUtil.sendError(sender, "Kamu tidak memiliki izin untuk perintah ini.");
                    return;
                }
                if (args.length < 2) {
                    MessageUtil.sendWarn(sender, "Gunakan: /role check <nama_pemain>");
                    return;
                }
                OfflinePlayer target = Bukkit.getOfflinePlayer(args[1]);
                String role = roleManager.getPlayerRole(target.getUniqueId());
                MessageUtil.sendCustom(sender,
                    Component.text("Role ", NamedTextColor.GRAY)
                        .append(Component.text(args[1], NamedTextColor.WHITE))
                        .append(Component.text(" saat ini: ", NamedTextColor.GRAY))
                        .append(Component.text(role.toUpperCase(), NamedTextColor.AQUA))
                );
            }
            case "set" -> {
                if (!sender.hasPermission("lnsmpp.admin.manage_role.set")) {
                    MessageUtil.sendError(sender, "Kamu tidak memiliki izin untuk perintah ini.");
                    return;
                }
                if (args.length < 3) {
                    MessageUtil.sendWarn(sender, "Gunakan: /role set <nama_pemain> <role>");
                    return;
                }
                String targetName = args[1];
                String roleName = args[2].toLowerCase();

                OfflinePlayer target = Bukkit.getOfflinePlayer(targetName);
                boolean success = roleManager.setPlayerRole(target.getUniqueId(), targetName, roleName);

                if (success) {
                    MessageUtil.sendCustom(sender,
                        Component.text("Berhasil mengubah role ", NamedTextColor.GREEN)
                            .append(Component.text(targetName, NamedTextColor.YELLOW))
                            .append(Component.text(" menjadi ", NamedTextColor.GREEN))
                            .append(Component.text(roleName.toUpperCase(), NamedTextColor.AQUA))
                    );
                } else {
                    MessageUtil.sendError(sender, "Role '" + roleName + "' tidak ditemukan di roles.yml!");
                }
            }
            default -> MessageUtil.sendError(sender, "Sub-perintah tidak dikenal. Gunakan: /role <set|check|reload>");
        }
    }

    @Override
    public @NotNull Collection<String> suggest(@NotNull CommandSourceStack stack, @NotNull String[] args) {
        CommandSender sender = stack.getSender();
        if (!sender.hasPermission("lnsmpp.admin.manage_role")) {
            return List.of();
        }

        if (args.length <= 1) {
            String current = args.length == 1 ? args[0].toLowerCase() : "";
            List<String> suggestions = new ArrayList<>();

            if (sender.hasPermission("lnsmpp.admin.manage_role.set")) suggestions.add("set");
            if (sender.hasPermission("lnsmpp.admin.manage_role.check")) suggestions.add("check");
            if (sender.hasPermission("lnsmpp.admin.manage_role.reload")) suggestions.add("reload");

            return suggestions.stream()
                .filter(s -> s.startsWith(current))
                .toList();
        }

        String subCommand = args[0].toLowerCase();

        if (args.length == 2 && (args[0].equalsIgnoreCase("set") || args[0].equalsIgnoreCase("check"))) {
            boolean canSuggestPlayer =
                (subCommand.equals("set") && sender.hasPermission("lnsmpp.admin.manage_role.set")) ||
                (subCommand.equals("check") && sender.hasPermission("lnsmpp.admin.manage_role.check"));

            if (canSuggestPlayer) {
                String current = args[1].toLowerCase();
                return Bukkit.getOnlinePlayers().stream()
                    .map(Player::getName)
                    .filter(name -> name.toLowerCase().startsWith(current))
                    .toList();
            }
        }

        if (args.length == 3 && args[0].equalsIgnoreCase("set")) {
            String current = args[2].toLowerCase();
            return roleManager.getAvailableRoles().stream()
                .filter(role -> role.startsWith(current))
                .toList();
        }

        return List.of();
    }
}
