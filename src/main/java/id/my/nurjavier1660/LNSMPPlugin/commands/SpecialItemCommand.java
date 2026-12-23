package id.my.nurjavier1660.LNSMPPlugin.commands;

import java.util.Collection;
import java.util.List;

import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;

import id.my.nurjavier1660.LNSMPPlugin.managers.SpecialItemManager;
import id.my.nurjavier1660.LNSMPPlugin.utils.MessageUtil;
import io.papermc.paper.command.brigadier.BasicCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;

public class SpecialItemCommand implements BasicCommand {
    private static final String ADMIN_PERM = "lnsmpp.admin.specialitem";
    private final SpecialItemManager specialItemManager;

    public SpecialItemCommand(SpecialItemManager specialItemManager) {
        this.specialItemManager = specialItemManager;
    }

    @Override
    public boolean canUse(@NotNull CommandSender sender) {
        return sender.hasPermission(ADMIN_PERM);
    }

    @Override
    public void execute(@NotNull CommandSourceStack stack, @NotNull String[] args) {
        CommandSender sender = stack.getSender();

        if (!(sender instanceof Player player)) {
            MessageUtil.sendError(sender, "Perintah ini hanya bisa digunakan oleh pemain di dalam game.");
            return;
        }

        if (!canUse(player)) {
            MessageUtil.sendError(player, "Kamu tidak memiliki izin untuk menjalankan perintah ini.");
            return;
        }

        if (args.length < 1) {
            MessageUtil.sendWarn(player, "Gunakan: /lnsmpp specialitem <" + String.join("|", specialItemManager.getItemNames()) + ">");
            return;
        }

        String itemName = args[0].toLowerCase();
        ItemStack item = specialItemManager.getByName(itemName);

        if (item == null) {
            MessageUtil.sendError(player, "Special item '" + itemName + "' tidak ditemukan.");
            return;
        }

        player.getInventory().addItem(item);
        MessageUtil.sendSuccess(player, "Kamu menerima special item: " + itemName + "!");
    }

    @Override
    public @NotNull Collection<String> suggest(@NotNull CommandSourceStack stack, @NotNull String[] args) {
        if (!canUse(stack.getSender())) {
            return List.of();
        }
        if (args.length <= 1) {
            String current = args.length == 1 ? args[0].toLowerCase() : "";
            return specialItemManager.getItemNames().stream()
                    .filter(name -> name.startsWith(current))
                    .toList();
        }
        return List.of();
    }
}
