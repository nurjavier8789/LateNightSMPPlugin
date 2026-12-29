package id.my.nurjavier1660.LNSMPPlugin.utils;

import org.bukkit.command.CommandSender;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.minimessage.MiniMessage;

public class MessageUtil {
    private static final MiniMessage MM = MiniMessage.miniMessage();
    private static final Component PREFIX = Component.text("[", NamedTextColor.GRAY)
            .append(Component.text("Late Night SMP", NamedTextColor.AQUA))
            .append(Component.text("] ", NamedTextColor.GRAY));

    public static void sendError(CommandSender sender, String message) {
        sender.sendMessage(PREFIX.append(MM.deserialize("<red>" + message + "</red>")));
    }

    public static void sendWarn(CommandSender sender, String message) {
        sender.sendMessage(PREFIX.append(MM.deserialize("<yellow>" + message + "</yellow>")));
    }

    public static void sendSuccess(CommandSender sender, String message) {
        sender.sendMessage(PREFIX.append(MM.deserialize("<green>" + message + "</green>")));
    }

    public static void sendCustom(CommandSender sender, Component message) {
        sender.sendMessage(PREFIX.append(message));
    }
}
