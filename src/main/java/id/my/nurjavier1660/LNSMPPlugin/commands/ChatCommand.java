package id.my.nurjavier1660.LNSMPPlugin.commands;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;

import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import id.my.nurjavier1660.LNSMPPlugin.listeners.ChatListener;
import id.my.nurjavier1660.LNSMPPlugin.managers.ChatChannelManager;
import id.my.nurjavier1660.LNSMPPlugin.managers.ChatChannelManager.Channel;
import id.my.nurjavier1660.LNSMPPlugin.utils.MessageUtil;
import io.papermc.paper.command.brigadier.BasicCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;

public class ChatCommand implements BasicCommand {
    private final ChatChannelManager channelManager;
    private final ChatListener chatListener;

    public ChatCommand(ChatChannelManager channelManager, ChatListener chatListener) {
        this.channelManager = channelManager;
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
            Channel current = channelManager.getChannel(player);
            MessageUtil.sendWarn(player, "Channel aktif saat ini: " + current.name() + ". Gunakan: /chat <world|global|mod> [pesan]");
            return;
        }

        Channel target = Channel.fromString(args[0]);
        if (target == null) {
            MessageUtil.sendError(player, "Channel '" + args[0] + "' tidak ditemukan. Pilihan: world, global, mod.");
            return;
        }

        if (!channelManager.canUseChannel(player, target)) {
            MessageUtil.sendError(player, "Kamu tidak memiliki izin untuk mengakses channel MOD.");
            return;
        }

        if (args.length == 1) {
            channelManager.setChannel(player, target);
            MessageUtil.sendSuccess(player, "Channel chat berhasil diubah ke " + target.name() + ".");
            return;
        }

        String message = String.join(" ", Arrays.copyOfRange(args, 1, args.length));
        chatListener.sendChannelMessage(player, target, message, false);
    }

    @Override
    public @NotNull Collection<String> suggest(@NotNull CommandSourceStack stack, @NotNull String[] args) {
        if (args.length <= 1) {
            List<String> options = new ArrayList<>();
            options.add("world");
            options.add("global");
            if (stack.getSender().hasPermission(ChatChannelManager.MOD_PERM)) {
                options.add("mod");
            }
            String input = args.length == 1 ? args[0].toLowerCase() : "";
            return options.stream().filter(s -> s.startsWith(input)).toList();
        }
        return List.of();
    }
}
