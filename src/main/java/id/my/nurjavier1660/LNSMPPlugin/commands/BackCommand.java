package id.my.nurjavier1660.LNSMPPlugin.commands;

import org.bukkit.Location;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import id.my.nurjavier1660.LNSMPPlugin.managers.BackManager;
import id.my.nurjavier1660.LNSMPPlugin.utils.MessageUtil;
import io.papermc.paper.command.brigadier.BasicCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;

public class BackCommand implements BasicCommand {
    private final BackManager backManager;

    public BackCommand(BackManager backManager) {
        this.backManager = backManager;
    }

    @Override
    public String permission() {
        return "lnsmpp.back";
    }

    @Override
    public void execute(@NotNull CommandSourceStack stack, @NotNull String[] args) {
        CommandSender sender = stack.getSender();
        if (!(sender instanceof Player player)) {
            MessageUtil.sendError(sender, "Perintah ini hanya bisa digunakan oleh pemain.");
            return;
        }

        Location lastLoc = backManager.getLastLocation(player);
        if (lastLoc == null || lastLoc.getWorld() == null) {
            MessageUtil.sendWarn(player, "Tidak ada lokasi sebelumnya untuk dikunjungi.");
            return;
        }

        player.teleport(lastLoc);
        MessageUtil.sendSuccess(player, "Kembali ke lokasi sebelumnya.");
    }
}
