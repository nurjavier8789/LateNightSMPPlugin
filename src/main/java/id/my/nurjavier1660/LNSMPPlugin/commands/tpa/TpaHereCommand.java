package id.my.nurjavier1660.LNSMPPlugin.commands.tpa;

import java.util.Collection;
import java.util.List;

import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import id.my.nurjavier1660.LNSMPPlugin.managers.TpaManager;
import id.my.nurjavier1660.LNSMPPlugin.managers.TpaManager.TpaType;
import id.my.nurjavier1660.LNSMPPlugin.utils.MessageUtil;
import io.papermc.paper.command.brigadier.BasicCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;

public class TpaHereCommand implements BasicCommand {
    private final TpaManager tpaManager;

    public TpaHereCommand(TpaManager tpaManager) {
        this.tpaManager = tpaManager;
    }

    @Override
    public String permission() {
        return "lnsmpp.tpahere";
    }

    @Override
    public void execute(@NotNull CommandSourceStack stack, @NotNull String[] args) {
        CommandSender sender = stack.getSender();
        if (!(sender instanceof Player player)) {
            MessageUtil.sendError(sender, "Perintah ini hanya bisa digunakan oleh pemain.");
            return;
        }
        if (args.length < 1) {
            MessageUtil.sendWarn(player, "Penggunaan: /tpahere <nama_pemain>");
            return;
        }
        Player target = Bukkit.getPlayerExact(args[0]);
        if (target == null) {
            MessageUtil.sendError(player, "Pemain '" + args[0] + "' tidak ditemukan atau sedang offline.");
            return;
        }
        tpaManager.sendRequest(player, target, TpaType.TPAHERE);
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
