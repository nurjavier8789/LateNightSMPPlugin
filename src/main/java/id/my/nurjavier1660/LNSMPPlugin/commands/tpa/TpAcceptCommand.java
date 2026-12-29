package id.my.nurjavier1660.LNSMPPlugin.commands.tpa;

import java.util.Collection;
import java.util.List;

import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import id.my.nurjavier1660.LNSMPPlugin.managers.TpaManager;
import id.my.nurjavier1660.LNSMPPlugin.utils.MessageUtil;
import io.papermc.paper.command.brigadier.BasicCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;

public class TpAcceptCommand implements BasicCommand {
    private final TpaManager tpaManager;

    public TpAcceptCommand(TpaManager tpaManager) {
        this.tpaManager = tpaManager;
    }

    @Override
    public String permission() {
        return "lnsmpp.tpaccept";
    }

    @Override
    public void execute(@NotNull CommandSourceStack stack, @NotNull String[] args) {
        CommandSender sender = stack.getSender();
        if (!(sender instanceof Player player)) {
            MessageUtil.sendError(sender, "Perintah ini hanya bisa digunakan oleh pemain.");
            return;
        }
        String senderName = args.length >= 1 ? args[0] : null;
        tpaManager.acceptRequest(player, senderName);
    }

    @Override
    public @NotNull Collection<String> suggest(@NotNull CommandSourceStack stack, @NotNull String[] args) {
        if (stack.getSender() instanceof Player player && args.length <= 1) {
            String current = args.length == 1 ? args[0].toLowerCase() : "";
            return tpaManager.getIncomingSenderNames(player.getUniqueId()).stream()
                    .filter(name -> name.toLowerCase().startsWith(current))
                    .toList();
        }
        return List.of();
    }
}
