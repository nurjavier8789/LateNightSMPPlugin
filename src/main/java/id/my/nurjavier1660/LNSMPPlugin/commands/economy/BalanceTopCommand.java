package id.my.nurjavier1660.LNSMPPlugin.commands.economy;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.UUID;

import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.CommandSender;
import org.jetbrains.annotations.NotNull;

import id.my.nurjavier1660.LNSMPPlugin.managers.EconomyManager;
import id.my.nurjavier1660.LNSMPPlugin.utils.MessageUtil;
import io.papermc.paper.command.brigadier.BasicCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;

public class BalanceTopCommand implements BasicCommand {
    private static final int ITEMS_PER_PAGE = 10;
    private final EconomyManager economyManager;
    private final MiniMessage mm = MiniMessage.miniMessage();

    public BalanceTopCommand(EconomyManager economyManager) {
        this.economyManager = economyManager;
    }

    @Override
    public void execute(@NotNull CommandSourceStack stack, @NotNull String[] args) {
        CommandSender sender = stack.getSender();
        List<?> sorted = economyManager.getTopBalances();

        if (sorted.isEmpty()) {
            MessageUtil.sendWarn(sender, "Belum ada data saldo pemain.");
            return;
        }

        int totalPages = (int) Math.ceil((double) sorted.size() / ITEMS_PER_PAGE);
        int page = 1;

        if (args.length >= 1) {
            try {
                page = Integer.parseInt(args[0]);
                if (page < 1) page = 1;
                if (page > totalPages) page = totalPages;
            } catch (NumberFormatException e) {
                MessageUtil.sendError(sender, "Nomor halaman harus berupa angka.");
                return;
            }
        }

        int startIndex = (page - 1) * ITEMS_PER_PAGE;
        int endIndex = Math.min(startIndex + ITEMS_PER_PAGE, sorted.size());

        long totalServerBalance = sorted.stream().mapToLong(value -> ((Entry<UUID,Long>) value).getValue()).sum();

        Component header = mm.deserialize(
                "<aqua> ---- <yellow>Peringkat saldo terbanyak LNSMP</yellow> -- <yellow>Hal. " + page + "/" + totalPages + "</yellow> ---- </aqua>"
        );
        sender.sendMessage(header);
        sender.sendMessage(mm.deserialize(
                "<gray>Total saldo server: <green>" + economyManager.formatRupiah(totalServerBalance) + "</green></gray>"
        ));

        for (int i = startIndex; i < endIndex; i++) {
            Map.Entry<UUID, Long> entry = (Entry<UUID, Long>) sorted.get(i);
            int rank = i + 1;

            OfflinePlayer offlinePlayer = Bukkit.getOfflinePlayer(entry.getKey());
            String name = offlinePlayer.getName() != null ? offlinePlayer.getName() : "Unknown";
            String formattedBalance = economyManager.formatRupiah(entry.getValue());

            String rankColor = switch (rank) {
                case 1 -> "<yellow><bold>";
                case 2 -> "<white><bold>";
                case 3 -> "<gold>";
                default -> "<gray>";
            };

            sender.sendMessage(mm.deserialize(
                    rankColor + "#" + rank + "</reset> <aqua>" + name + "</aqua> <dark_gray>-</dark_gray> <green>" + formattedBalance + "</green>"
            ));
        }

        if (page < totalPages) {
            sender.sendMessage(mm.deserialize(
                    "<gray>Ketik <yellow>/baltop " + (page + 1) + "</yellow> untuk halaman selanjutnya.</gray>"
            ));
        }
    }

    @Override
    public @NotNull Collection<String> suggest(@NotNull CommandSourceStack stack, @NotNull String[] args) {
        if (args.length <= 1) {
            int total = economyManager.getTopBalances().size();
            int totalPages = Math.max(1, (int) Math.ceil((double) total / ITEMS_PER_PAGE));
            String current = args.length == 1 ? args[0] : "";
            return java.util.stream.IntStream.rangeClosed(1, totalPages)
                    .mapToObj(String::valueOf)
                    .filter(s -> s.startsWith(current))
                    .toList();
        }
        return List.of();
    }
}
