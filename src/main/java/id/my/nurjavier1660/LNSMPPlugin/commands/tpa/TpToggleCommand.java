package id.my.nurjavier1660.LNSMPPlugin.commands.tpa;

import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import id.my.nurjavier1660.LNSMPPlugin.managers.TpaManager;
import id.my.nurjavier1660.LNSMPPlugin.utils.MessageUtil;
import io.papermc.paper.command.brigadier.BasicCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;

public class TpToggleCommand implements BasicCommand {
    private final TpaManager tpaManager;

    public TpToggleCommand(TpaManager tpaManager) {
        this.tpaManager = tpaManager;
    }

    @Override
    public String permission() {
        return "lnsmpp.tptoggle";
    }

    @Override
    public void execute(@NotNull CommandSourceStack stack, @NotNull String[] args) {
        CommandSender sender = stack.getSender();
        if (!(sender instanceof Player player)) {
            MessageUtil.sendError(sender, "Perintah ini hanya bisa digunakan oleh pemain.");
            return;
        }

        boolean enabled = tpaManager.toggleTpa(player);
        if (enabled) {
            MessageUtil.sendSuccess(player, "Permintaan TPA masuk sekarang <green>AKTIF</green>.");
        } else {
            MessageUtil.sendWarn(player, "Permintaan TPA masuk sekarang <red>NONAKTIF</red>.");
        }
    }
}
