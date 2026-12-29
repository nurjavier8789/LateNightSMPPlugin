package id.my.nurjavier1660.LNSMPPlugin.commands;

import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import id.my.nurjavier1660.LNSMPPlugin.managers.VanishManager;
import id.my.nurjavier1660.LNSMPPlugin.utils.MessageUtil;
import io.papermc.paper.command.brigadier.BasicCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;

public class VanishCommand implements BasicCommand {
    private final VanishManager vanishManager;

    public VanishCommand(VanishManager vanishManager) {
        this.vanishManager = vanishManager;
    }

    @Override
    public String permission() {
        return VanishManager.PERM_VANISH;
    }

    @Override
    public void execute(@NotNull CommandSourceStack stack, @NotNull String[] args) {
        CommandSender sender = stack.getSender();
        if (!(sender instanceof Player player)) {
            MessageUtil.sendError(sender, "Perintah ini hanya bisa digunakan oleh pemain.");
            return;
        }

        boolean nowVanished = vanishManager.toggleVanish(player);
        if (nowVanished) {
            MessageUtil.sendSuccess(player, "Mode Vanish AKTIF. Pemain biasa tidak dapat melihatmu.");
        } else {
            MessageUtil.sendError(player, "Mode Vanish NONAKTIF. Kamu kembali terlihat oleh semua pemain.");
        }
    }
}
