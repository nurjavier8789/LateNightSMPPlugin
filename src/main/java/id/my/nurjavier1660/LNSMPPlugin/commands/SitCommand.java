package id.my.nurjavier1660.LNSMPPlugin.commands;

import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import id.my.nurjavier1660.LNSMPPlugin.managers.SitManager;
import id.my.nurjavier1660.LNSMPPlugin.utils.MessageUtil;
import io.papermc.paper.command.brigadier.BasicCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;

public class SitCommand implements BasicCommand {
    private final SitManager sitManager;

    public SitCommand(SitManager sitManager) {
        this.sitManager = sitManager;
    }

    @Override
    public void execute(@NotNull CommandSourceStack stack, @NotNull String[] args) {
        CommandSender sender = stack.getSender();
        if (!(sender instanceof Player player)) {
            MessageUtil.sendError(sender, "Perintah ini hanya bisa digunakan oleh pemain.");
            return;
        }

        if (sitManager.isSitting(player)) {
            sitManager.unsit(player);
            return;
        }

        boolean onGround = !player.getLocation().clone().subtract(0, 0.1, 0).getBlock().isPassable();
        if (!onGround) {
            MessageUtil.sendWarn(player, "Kamu harus berada di atas tanah untuk duduk.");
            return;
        }

        sitManager.sit(player);
    }
}
