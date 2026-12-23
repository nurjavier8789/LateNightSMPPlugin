package id.my.nurjavier1660.LNSMPPlugin.commands;

import java.util.Collection;
import java.util.List;

import org.bukkit.Location;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import id.my.nurjavier1660.LNSMPPlugin.managers.LocationManager;
import id.my.nurjavier1660.LNSMPPlugin.utils.MessageUtil;
import io.papermc.paper.command.brigadier.BasicCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;

public class LocationCommand implements BasicCommand {
    public static final String ADMIN_PERM = "lnsmpp.admin.warp";

    private final LocationManager locationManager;
    private final String action;

    public LocationCommand(LocationManager locationManager, String action) {
        this.locationManager = locationManager;
        this.action = action.toLowerCase();
    }

    @Override
    public boolean canUse(@NotNull CommandSender sender) {
        return switch (action) {
            case "setspawn", "setlobby", "setwarp", "delwarp" -> sender.hasPermission(ADMIN_PERM);
            default -> true;
        };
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

        switch (action) {
            case "setspawn" -> {
                locationManager.setSpawn(player.getLocation());
                MessageUtil.sendSuccess(player, "Lokasi spawn berhasil disimpan ke warplocation.yml!");
            }
            case "spawn" -> {
                Location spawn = locationManager.getSpawn();
                if (spawn == null) {
                    MessageUtil.sendError(player, "Lokasi spawn belum diatur oleh admin.");
                    return;
                }
                player.teleport(spawn);
                MessageUtil.sendSuccess(player, "Teleportasi ke spawn.");
            }
            case "setlobby" -> {
                locationManager.setLobby(player.getLocation());
                MessageUtil.sendSuccess(player, "Lokasi lobby berhasil disimpan ke warplocation.yml!");
            }
            case "lobby" -> {
                Location lobby = locationManager.getLobby();
                if (lobby == null) {
                    MessageUtil.sendError(player, "Lokasi lobby belum diatur oleh admin.");
                    return;
                }
                player.teleport(lobby);
                MessageUtil.sendSuccess(player, "Teleportasi ke lobby.");
            }
            case "setwarp" -> {
                if (args.length < 1) {
                    MessageUtil.sendWarn(player, "Gunakan: /setwarp <nama>");
                    return;
                }
                String warpName = args[0].toLowerCase();
                locationManager.setWarp(warpName, player.getLocation());
                MessageUtil.sendSuccess(player, "Warp '" + warpName + "' berhasil disimpan ke warplocation.yml!");
            }
            case "delwarp" -> {
                if (args.length < 1) {
                    MessageUtil.sendWarn(player, "Gunakan: /delwarp <nama>");
                    return;
                }
                String warpName = args[0].toLowerCase();
                if (locationManager.deleteWarp(warpName)) {
                    MessageUtil.sendSuccess(player, "Warp '" + warpName + "' berhasil dihapus.");
                } else {
                    MessageUtil.sendError(player, "Warp '" + warpName + "' tidak ditemukan.");
                }
            }
            case "warp" -> {
                if (args.length < 1) {
                    MessageUtil.sendWarn(player, "Gunakan: /warp <nama>");
                    return;
                }
                String warpName = args[0].toLowerCase();
                Location warp = locationManager.getWarp(warpName);
                if (warp == null) {
                    MessageUtil.sendError(player, "Warp '" + warpName + "' tidak ditemukan.");
                    return;
                }
                player.teleport(warp);
                MessageUtil.sendSuccess(player, "Teleportasi ke warp '" + warpName + "'.");
            }
            case "warps" -> {
                List<String> warps = locationManager.getWarpNames();
                if (warps.isEmpty()) {
                    MessageUtil.sendWarn(player, "Belum ada warp yang tersedia.");
                    return;
                }
                MessageUtil.sendSuccess(player, "Daftar Warp (" + warps.size() + "): " + String.join(", ", warps));
            }
        }
    }

    @Override
    public @NotNull Collection<String> suggest(@NotNull CommandSourceStack stack, @NotNull String[] args) {
        if ((action.equals("warp") || action.equals("delwarp")) && args.length <= 1) {
            if (action.equals("delwarp") && !canUse(stack.getSender())) {
                return List.of();
            }
            String input = args.length == 1 ? args[0].toLowerCase() : "";
            return locationManager.getWarpNames().stream()
                    .filter(name -> name.startsWith(input))
                    .toList();
        }
        return List.of();
    }
}
