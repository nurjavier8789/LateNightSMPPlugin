package id.my.nurjavier1660.LNSMPPlugin.commands;

import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.jetbrains.annotations.NotNull;

import id.my.nurjavier1660.LNSMPPlugin.utils.MessageUtil;
import io.papermc.paper.command.brigadier.BasicCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import net.kyori.adventure.text.minimessage.MiniMessage;

public class DisposalCommand implements BasicCommand {
    private static final MiniMessage MM = MiniMessage.miniMessage();

    @Override
    public String permission() {
        return "lnsmpp.command.disposal";
    }

    @Override
    public void execute(@NotNull CommandSourceStack stack, @NotNull String[] args) {
        CommandSender sender = stack.getSender();
        if (!(sender instanceof Player player)) {
            MessageUtil.sendError(sender, "Perintah ini hanya bisa digunakan oleh pemain.");
            return;
        }

        Inventory trash = Bukkit.createInventory(null, 36, MM.deserialize("<dark_red>Disposal</dark_red>"));
        player.openInventory(trash);
    }
}
