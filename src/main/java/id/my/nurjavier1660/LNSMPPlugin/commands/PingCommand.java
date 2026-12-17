package id.my.nurjavier1660.LNSMPPlugin.commands;

import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import id.my.nurjavier1660.LNSMPPlugin.utils.MessageUtil;
import io.papermc.paper.command.brigadier.BasicCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;

public class PingCommand implements BasicCommand {
    @Override
    public void execute(@NotNull CommandSourceStack stack, @NotNull String[] args) {
        CommandSender sender = stack.getSender();

        if (sender instanceof Player player) {
            int ping = player.getPing();
            NamedTextColor pingColor = getPingColor(ping);

            sender.sendMessage(
                Component.text("Ping: ", NamedTextColor.GRAY).append(Component.text(ping + "ms", pingColor))
            );
        } else {
            MessageUtil.sendWarn(sender, "Perintah ini hanya bisa digunakan oleh pemain.");
        }
    }

    private NamedTextColor getPingColor(int ping) {
        if (ping < 60) {
            return NamedTextColor.GREEN;
        } else if (ping < 120) {
            return NamedTextColor.YELLOW;
        } else if (ping < 200) {
            return NamedTextColor.GOLD;
        } else {
            return NamedTextColor.RED;
        }
    }
}
