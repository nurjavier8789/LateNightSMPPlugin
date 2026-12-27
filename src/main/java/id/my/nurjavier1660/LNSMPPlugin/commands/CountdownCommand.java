package id.my.nurjavier1660.LNSMPPlugin.commands;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Collection;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

import org.bukkit.command.CommandSender;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;

import id.my.nurjavier1660.LNSMPPlugin.managers.CountdownManager;
import id.my.nurjavier1660.LNSMPPlugin.managers.CountdownManager.CountdownEntry;
import id.my.nurjavier1660.LNSMPPlugin.utils.MessageUtil;

import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;

public class CountdownCommand {
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd-MM-yyyy");
    private static final DateTimeFormatter TIME_HM = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter TIME_HMS = DateTimeFormatter.ofPattern("HH:mm:ss");

    private final CountdownManager manager;

    public CountdownCommand(CountdownManager manager) {
        this.manager = manager;
    }

    public LiteralArgumentBuilder<CommandSourceStack> buildBrigadier() {
        return Commands.literal("countdown")
                .requires(src -> src.getSender().hasPermission("lnsmpp.admin.countdown"))
                .then(Commands.literal("list")
                        .executes(ctx -> {
                            handleList(ctx.getSource().getSender());
                            return 1;
                        }))
                .then(Commands.literal("stop")
                        .then(Commands.argument("nama_cd", StringArgumentType.word())
                                .suggests((ctx, builder) -> {
                                    String rem = builder.getRemainingLowerCase();
                                    manager.getCountdowns().stream()
                                            .map(e -> e.name)
                                            .filter(n -> n.toLowerCase().startsWith(rem))
                                            .forEach(builder::suggest);
                                    return builder.buildFuture();
                                })
                                .executes(ctx -> {
                                    handleStop(ctx.getSource().getSender(), StringArgumentType.getString(ctx, "nama_cd"));
                                    return 1;
                                })))
                .then(Commands.argument("cooldown_id", StringArgumentType.word())
                        .then(Commands.argument("display_name", StringArgumentType.string())
                                .then(Commands.argument("date_or_duration", StringArgumentType.word())
                                        .suggests((ctx, builder) -> {
                                            builder.suggest("60");
                                            builder.suggest("300");
                                            builder.suggest("01-01-2027");
                                            return builder.buildFuture();
                                        })
                                        .executes(ctx -> {
                                            handleStart(
                                                    ctx.getSource().getSender(),
                                                    StringArgumentType.getString(ctx, "cooldown_id"),
                                                    StringArgumentType.getString(ctx, "display_name"),
                                                    StringArgumentType.getString(ctx, "date_or_duration"),
                                                    new String[0]
                                            );
                                            return 1;
                                        })
                                        .then(Commands.argument("hour_or_flags", StringArgumentType.greedyString())
                                        .suggests((ctx, builder) -> {
                                            String fullInput = builder.getRemaining();
                                            int lastSpace = fullInput.lastIndexOf(' ');

                                            var subBuilder = (lastSpace >= 0)
                                                    ? builder.createOffset(builder.getStart() + lastSpace + 1)
                                                    : builder;

                                            String currentWord = subBuilder.getRemainingLowerCase();
                                            String lowerFull = fullInput.toLowerCase();

                                            if (lastSpace < 0) {
                                                String target = StringArgumentType.getString(ctx, "date_or_duration");
                                                if (target.contains("-")) {
                                                    for (String t : new String[]{"00:00", "23:59:59"}) {
                                                        if (t.startsWith(currentWord)) {
                                                            subBuilder.suggest(t);
                                                        }
                                                    }
                                                }
                                            }

                                            String[] flags = {"--enable-bossbar", "--enable-sound", "--enable-title", "--dramatic"};
                                            for (String flag : flags) {
                                                if (!lowerFull.contains(flag) && flag.startsWith(currentWord)) {
                                                    subBuilder.suggest(flag);
                                                }
                                            }

                                            return subBuilder.buildFuture();
                                        })
                                        .executes(ctx -> {
                                            String rest = StringArgumentType.getString(ctx, "hour_or_flags").trim();
                                            String[] restParts = rest.isEmpty() ? new String[0] : rest.split("\\s+");
                                            handleStart(
                                                    ctx.getSource().getSender(),
                                                    StringArgumentType.getString(ctx, "cooldown_id"),
                                                    StringArgumentType.getString(ctx, "display_name"),
                                                    StringArgumentType.getString(ctx, "date_or_duration"),
                                                    restParts
                                            );
                                            return 1;
                                        })))));
    }

    private void handleList(CommandSender sender) {
        Collection<CountdownEntry> list = manager.getCountdowns();
        if (list.isEmpty()) {
            MessageUtil.sendWarn(sender, "Tidak ada countdown yang aktif.");
            return;
        }
        MessageUtil.sendSuccess(sender, "Daftar Countdown Aktif (" + list.size() + "):");
        long now = System.currentTimeMillis();
        for (CountdownEntry e : list) {
            long remainSec = Math.max(0, (e.targetTimeMs - now) / 1000L);
            sender.sendMessage("§e- §f" + e.name + " §7(" + e.displayName + ") §7→ §b" + CountdownManager.formatDuration(remainSec));
        }
    }

    private void handleStop(CommandSender sender, String name) {
        if (manager.stopCountdown(name)) {
            MessageUtil.sendSuccess(sender, "Countdown '" + name + "' berhasil dihentikan.");
        } else {
            MessageUtil.sendError(sender, "Countdown '" + name + "' tidak ditemukan.");
        }
    }

    private void handleStart(CommandSender sender, String name, String rawDisplay, String targetArg, String[] extraArgs) {
        String displayName = rawDisplay.replace("_", " ");
        long now = System.currentTimeMillis();
        long targetMs;
        int flagStartIndex = 0;

        if (targetArg.contains("-")) {
            LocalDate date;
            try {
                date = LocalDate.parse(targetArg, DATE_FMT);
            } catch (DateTimeParseException e) {
                MessageUtil.sendError(sender, "Format tanggal salah! Gunakan dd-MM-yyyy (contoh: 01-01-2027).");
                return;
            }

            LocalTime time = LocalTime.MIDNIGHT;
            if (extraArgs.length > 0 && !extraArgs[0].startsWith("--")) {
                try {
                    if (extraArgs[0].length() == 5) {
                        time = LocalTime.parse(extraArgs[0], TIME_HM);
                    } else {
                        time = LocalTime.parse(extraArgs[0], TIME_HMS);
                    }
                    flagStartIndex = 1;
                } catch (DateTimeParseException e) {
                    MessageUtil.sendError(sender, "Format jam salah! Gunakan HH:mm atau HH:mm:ss (contoh: 00:00).");
                    return;
                }
            }

            targetMs = LocalDateTime.of(date, time)
                    .atZone(CountdownManager.WIB_ZONE)
                    .toInstant()
                    .toEpochMilli();
        } else {
            try {
                long seconds = Long.parseLong(targetArg);
                if (seconds <= 0) {
                    MessageUtil.sendError(sender, "Durasi harus lebih dari 0 detik.");
                    return;
                }
                targetMs = now + (seconds * 1000L);
            } catch (NumberFormatException e) {
                MessageUtil.sendError(sender, "Durasi harus berupa angka detik atau tanggal dd-MM-yyyy.");
                return;
            }
        }

        if (targetMs <= now) {
            MessageUtil.sendError(sender, "Waktu target sudah lewat!");
            return;
        }

        boolean bossbar = false;
        boolean sound = false;
        boolean title = false;
        boolean dramatic = false;

        for (int i = flagStartIndex; i < extraArgs.length; i++) {
            switch (extraArgs[i].toLowerCase()) {
                case "--enable-bossbar" -> bossbar = true;
                case "--enable-sound" -> sound = true;
                case "--enable-title" -> title = true;
                case "--dramatic" -> dramatic = true;
            }
        }

        CountdownEntry entry = new CountdownEntry(name, displayName, now, targetMs, bossbar, sound, title, dramatic);
        manager.addCountdown(entry);

        long remainSec = (targetMs - now) / 1000L;
        MessageUtil.sendSuccess(sender, "Countdown '" + displayName + "' (" + name + ") dimulai! Sisa waktu: " + CountdownManager.formatDuration(remainSec));
    }
}
