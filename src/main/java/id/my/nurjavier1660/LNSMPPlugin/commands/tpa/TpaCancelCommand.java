package id.my.nurjavier1660.LNSMPPlugin.commands.tpa;

import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import id.my.nurjavier1660.LNSMPPlugin.managers.TpaManager;
import id.my.nurjavier1660.LNSMPPlugin.utils.MessageUtil;
import io.papermc.paper.command.brigadier.BasicCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;

public class TpaCancelCommand implements BasicCommand {
    private final TpaManager tpaManager;

    public TpaCancelCommand(TpaManager tpaManager) {
        this.tpaManager = tpaManager;
    }

    @Override
    public String permission() {
        return "lnsmpp.tpacancel";
    }

    @Override
    public void execute(@NotNull CommandSourceStack stack, @NotNull String[] args) {
        CommandSender sender = stack.getSender();
        if (!(sender instanceof Player player)) {
            MessageUtil.sendError(sender, "Perintah ini hanya bisa digunakan oleh pemain.");
            return;
        }
        tpaManager.cancelOutgoing(player);
    }
}
