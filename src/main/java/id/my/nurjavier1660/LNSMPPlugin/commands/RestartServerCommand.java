package id.my.nurjavier1660.LNSMPPlugin.commands;

import java.time.Duration;
import java.util.Collection;
import java.util.List;

import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;
import org.jetbrains.annotations.NotNull;

import id.my.nurjavier1660.LNSMPPlugin.LNSMPPlugin;
import id.my.nurjavier1660.LNSMPPlugin.utils.MessageUtil;
import io.papermc.paper.command.brigadier.BasicCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.title.Title;

public class RestartServerCommand implements BasicCommand {
    private final LNSMPPlugin plugin;
    private final MiniMessage mm = MiniMessage.miniMessage();
    private static final String ADMIN_PERM = "lnsmpp.admin.restartserver";

    private BukkitTask restartTask;
    private int secondsLeft = 0;

    public RestartServerCommand(LNSMPPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean canUse(@NotNull CommandSender sender) {
        return sender.hasPermission(ADMIN_PERM);
    }

    @Override
    public void execute(@NotNull CommandSourceStack stack, @NotNull String[] args) {
        CommandSender sender = stack.getSender();

        if (!canUse(sender)) {
            MessageUtil.sendError(sender, "Kamu tidak memiliki izin untuk menjalankan perintah ini.");
            return;
        }

        if (args.length < 1) {
            MessageUtil.sendWarn(sender, "Gunakan: /lnsmpp restartserver <detik|cancel>");
            return;
        }

        String arg = args[0];

        if (arg.equalsIgnoreCase("cancel")) {
            if (restartTask == null) {
                MessageUtil.sendWarn(sender, "Tidak ada jadwal restart yang sedang berjalan.");
                return;
            }
            cancelTask();
            Bukkit.broadcast(mm.deserialize("<green><bold>[SERVER]</bold> Jadwal restart server telah <white>dibatalkan</white>!</green>"));
            return;
        }

        int seconds;
        try {
            seconds = Integer.parseInt(arg);
            if (seconds < 1 || seconds > 86400) {
                MessageUtil.sendError(sender, "Masukkan angka antara 1 sampai 86400 detik.");
                return;
            }
        } catch (NumberFormatException e) {
            MessageUtil.sendError(sender, "Argumen harus berupa angka detik atau 'cancel'.");
            return;
        }

        if (restartTask != null) {
            cancelTask();
        }

        secondsLeft = seconds;
        handleNotification(secondsLeft, true);

        restartTask = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            secondsLeft--;

            if (secondsLeft <= 0) {
                cancelTask();
                Bukkit.broadcast(mm.deserialize("<red><bold>[SERVER]</bold> Server sedang direstart sekarang...</red>"));
                Bukkit.savePlayers();
                Bukkit.getServer().restart();
                return;
            }

            handleNotification(secondsLeft, false);
        }, 20L, 20L);

        sender.sendMessage(mm.deserialize("<green>Jadwal restart server dimulai dalam <white>" + formatTime(seconds) + "</white>. Gunakan /lnsmpp restartserver cancel untuk membatalkan.</green>"));
    }

    private void handleNotification(int sec, boolean isInitial) {
        boolean sendChat = false;
        boolean playTenMinSound = false;
        boolean showTitle = false;

        if (isInitial) {
            sendChat = true;
        } else if (sec > 600) {
            if (sec % 600 == 0) {
                sendChat = true;
            }
        } else if (sec == 600) {
            sendChat = true;
            playTenMinSound = true;
        } else if (sec > 0) {
            if (sec % 300 == 0 || sec == 60 || sec == 30 || sec == 15 || sec == 10 || sec <= 5) {
                sendChat = true;
            }
        }

        if (sec <= 5 && sec >= 1) {
            showTitle = true;
        }

        if (sendChat) {
            String timeStr = formatTime(sec);
            Bukkit.broadcast(mm.deserialize("<gold><bold>[SERVER]</bold> Server akan direstart dalam <red><bold>" + timeStr + "</bold></red>!\nPastikan simpan progres kalian!</gold>"));
        }

        if (playTenMinSound) {
            for (Player player : Bukkit.getOnlinePlayers()) {
                player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_BELL, 1.0f, 1.0f);
            }
        }

        if (showTitle) {
            Title.Times times = Title.Times.times(
                    Duration.ZERO,
                    Duration.ofMillis(1100),
                    Duration.ofMillis(200)
            );
            Component titleComp = mm.deserialize("<red><bold>RESTART SERVER</bold></red>");
            Component subtitleComp = mm.deserialize("<yellow>Dalam <white><bold>" + sec + "</bold></white> detik...</yellow>");
            Title title = Title.title(titleComp, subtitleComp, times);

            for (Player player : Bukkit.getOnlinePlayers()) {
                player.showTitle(title);
                player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 1.0f, 1.0f);
            }
        }
    }

    private String formatTime(int totalSeconds) {
        if (totalSeconds >= 60) {
            int minutes = totalSeconds / 60;
            int seconds = totalSeconds % 60;
            if (seconds == 0) {
                return minutes + " menit";
            }
            return minutes + " menit " + seconds + " detik";
        }
        return totalSeconds + " detik";
    }

    public void cancelTask() {
        if (restartTask != null) {
            restartTask.cancel();
            restartTask = null;
        }
        secondsLeft = 0;
    }

    @Override
    public @NotNull Collection<String> suggest(@NotNull CommandSourceStack stack, @NotNull String[] args) {
        if (!canUse(stack.getSender())) {
            return List.of();
        }
        if (args.length <= 1) {
            String current = args.length == 1 ? args[0].toLowerCase() : "";
            return List.of("10", "30", "60", "300", "600", "1200", "cancel").stream()
                    .filter(s -> s.startsWith(current))
                    .toList();
        }
        return List.of();
    }
}
