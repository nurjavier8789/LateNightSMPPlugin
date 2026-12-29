package id.my.nurjavier1660.LNSMPPlugin.commands.home;

import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import id.my.nurjavier1660.LNSMPPlugin.managers.HomeManager;
import id.my.nurjavier1660.LNSMPPlugin.utils.MessageUtil;
import io.papermc.paper.command.brigadier.BasicCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;

public class SetHomeCommand implements BasicCommand {
    private final HomeManager homeManager;

    public SetHomeCommand(HomeManager homeManager) {
        this.homeManager = homeManager;
    }

    @Override
    public String permission() {
        return "lnsmpp.sethome";
    }

    @Override
    public void execute(@NotNull CommandSourceStack stack, @NotNull String[] args) {
        CommandSender sender = stack.getSender();
        if (!(sender instanceof Player player)) {
            MessageUtil.sendError(sender, "Perintah ini hanya bisa digunakan oleh pemain.");
            return;
        }

        String homeName = args.length >= 1 ? args[0].toLowerCase() : "home";
        if (!homeName.matches("[a-z0-9_\\-]+")) {
            MessageUtil.sendError(player, "Nama home hanya boleh berisi huruf, angka, garis bawah (_), atau strip (-).");
            return;
        }

        homeManager.setHome(player, homeName);
        MessageUtil.sendSuccess(player, "Home " + homeName + " berhasil disimpan di lokasi ini.");
    }
}
