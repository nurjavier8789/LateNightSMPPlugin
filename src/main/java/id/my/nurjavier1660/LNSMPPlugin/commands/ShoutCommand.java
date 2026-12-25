package id.my.nurjavier1660.LNSMPPlugin.commands;

import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import id.my.nurjavier1660.LNSMPPlugin.listeners.ChatListener;
import id.my.nurjavier1660.LNSMPPlugin.managers.ChatChannelManager.Channel;
import id.my.nurjavier1660.LNSMPPlugin.utils.MessageUtil;
import io.papermc.paper.command.brigadier.BasicCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;

public class ShoutCommand implements BasicCommand {
    private final ChatListener chatListener;

    public ShoutCommand(ChatListener chatListener) {
        this.chatListener = chatListener;
    }

    @Override
    public void execute(@NotNull CommandSourceStack stack, @NotNull String[] args) {
        CommandSender sender = stack.getSender();
        if (!(sender instanceof Player player)) {
            MessageUtil.sendError(sender, "Perintah ini hanya bisa digunakan oleh pemain.");
            return;
        }

        if (args.length < 1) {
            MessageUtil.sendWarn(player, "Gunakan: /shout <pesan>");
            return;
        }

        String message = String.join(" ", args);
        chatListener.sendChannelMessage(player, Channel.GLOBAL, message, true);
    }
}
