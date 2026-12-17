package id.my.nurjavier1660.LNSMPPlugin.commands;

import org.bukkit.command.CommandSender;
import org.jetbrains.annotations.NotNull;

import id.my.nurjavier1660.LNSMPPlugin.LNSMPPlugin;
import id.my.nurjavier1660.LNSMPPlugin.utils.MessageUtil;
import io.papermc.paper.command.brigadier.BasicCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;

public class ReloadCommand implements BasicCommand {
    private final LNSMPPlugin plugin;

    public ReloadCommand(LNSMPPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean canUse(@NotNull CommandSender sender) {
        return sender.hasPermission("lnsmpp.admin.reload");
    }

    @Override
    public void execute(@NotNull CommandSourceStack stack, @NotNull String[] args) {
        CommandSender sender = stack.getSender();

        if (!sender.hasPermission("lnsmpp.admin.reload")) {
            MessageUtil.sendError(sender, "Kamu tidak memiliki izin untuk perintah ini.");
            return;
        }

        plugin.reloadAll();
        MessageUtil.sendSuccess(sender, "Plugin config reloaded!");
    }
}
