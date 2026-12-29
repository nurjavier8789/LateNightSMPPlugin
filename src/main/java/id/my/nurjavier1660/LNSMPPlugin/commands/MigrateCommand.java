package id.my.nurjavier1660.LNSMPPlugin.commands;

import java.util.Collection;
import java.util.List;

import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.NotNull;

import id.my.nurjavier1660.LNSMPPlugin.managers.HomeManager;
import id.my.nurjavier1660.LNSMPPlugin.managers.HomeManager.MigrationResult;
import id.my.nurjavier1660.LNSMPPlugin.utils.MessageUtil;
import io.papermc.paper.command.brigadier.BasicCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;

public class MigrateCommand implements BasicCommand {
    private static final String PERM_MIGRATE = "lnsmpp.admin.migrate";

    private final JavaPlugin plugin;
    private final HomeManager homeManager;

    public MigrateCommand(JavaPlugin plugin, HomeManager homeManager) {
        this.plugin = plugin;
        this.homeManager = homeManager;
    }

    @Override
    public String permission() {
        return PERM_MIGRATE;
    }

    @Override
    public void execute(@NotNull CommandSourceStack stack, @NotNull String[] args) {
        CommandSender sender = stack.getSender();

        if (args.length < 1) {
            MessageUtil.sendWarn(sender, "Penggunaan: /lnsmpp migrate <fitur> (contoh: homes)");
            return;
        }

        String feature = args[0].toLowerCase();
        switch (feature) {
            case "homes" -> runHomeMigration(sender);
            default -> MessageUtil.sendError(sender, "Fitur migrasi '" + feature + "' tidak dikenal. Tersedia: homes.");
        }
    }

    private void runHomeMigration(CommandSender sender) {
        MessageUtil.sendSuccess(sender, "Memulai migrasi data home dari EssentialsX di background...");

        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            MigrationResult result = homeManager.migrateFromEssentials();

            Bukkit.getScheduler().runTask(plugin, () -> {
                if (result.playersMigrated() == -1) {
                    MessageUtil.sendError(sender, "Folder plugins/Essentials/userdata tidak ditemukan.");
                    return;
                }

                MessageUtil.sendSuccess(sender,
                        "Migrasi home selesai! Berhasil memigrasi " + result.homesMigrated()
                        + " home dari " + result.playersMigrated()
                        + " pemain (dilewati: " + result.filesSkipped() + " file tanpa home)."
                );
            });
        });
    }

    @Override
    public @NotNull Collection<String> suggest(@NotNull CommandSourceStack stack, @NotNull String[] args) {
        if (!stack.getSender().hasPermission(PERM_MIGRATE)) {
            return List.of();
        }
        if (args.length <= 1) {
            String current = args.length == 1 ? args[0].toLowerCase() : "";
            return List.of("homes").stream()
                    .filter(s -> s.startsWith(current))
                    .toList();
        }
        return List.of();
    }
}
