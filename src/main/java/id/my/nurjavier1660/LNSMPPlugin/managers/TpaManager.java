package id.my.nurjavier1660.LNSMPPlugin.managers;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

import id.my.nurjavier1660.LNSMPPlugin.utils.MessageUtil;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.MiniMessage;

public class TpaManager {
    public enum TpaType {
        TPA,
        TPAHERE
    }

    public static class TpaRequest {
        private final UUID senderUuid;
        private final UUID targetUuid;
        private final TpaType type;
        private final BukkitTask expireTask;

        public TpaRequest(UUID senderUuid, UUID targetUuid, TpaType type, BukkitTask expireTask) {
            this.senderUuid = senderUuid;
            this.targetUuid = targetUuid;
            this.type = type;
            this.expireTask = expireTask;
        }

        public UUID getSenderUuid() { return senderUuid; }
        public UUID getTargetUuid() { return targetUuid; }
        public TpaType getType() { return type; }
        public BukkitTask getExpireTask() { return expireTask; }
    }

    private static final long TIMEOUT_TICKS = 20L * 60L;
    private static final MiniMessage MM = MiniMessage.miniMessage();

    private final JavaPlugin plugin;
    private final VanishManager vanishManager;

    private final Map<UUID, LinkedHashMap<UUID, TpaRequest>> incomingRequests = new LinkedHashMap<>();
    private final Set<UUID> disabledPlayers = new HashSet<>();

    public TpaManager(JavaPlugin plugin, VanishManager vanishManager) {
        this.plugin = plugin;
        this.vanishManager = vanishManager;
    }

    public boolean isTpaEnabled(UUID uuid) {
        return !disabledPlayers.contains(uuid);
    }

    public boolean toggleTpa(Player player) {
        UUID uuid = player.getUniqueId();
        if (disabledPlayers.contains(uuid)) {
            disabledPlayers.remove(uuid);
            return true;
        } else {
            disabledPlayers.add(uuid);
            return false;
        }
    }

    public void sendRequest(Player sender, Player target, TpaType type) {
        UUID senderUuid = sender.getUniqueId();
        UUID targetUuid = target.getUniqueId();

        if (senderUuid.equals(targetUuid)) {
            MessageUtil.sendError(sender, "Kamu tidak bisa mengirim permintaan teleport ke dirimu sendiri.");
            return;
        }

        if (vanishManager != null && vanishManager.isVanished(target) && !sender.hasPermission(VanishManager.PERM_SEE)) {
            MessageUtil.sendError(sender, "Pemain '" + target.getName() + "' tidak ditemukan atau sedang offline.");
            return;
        }

        if (!isTpaEnabled(targetUuid)) {
            MessageUtil.sendWarn(sender, target.getName() + " sedang menonaktifkan permintaan teleport.");
            return;
        }

        LinkedHashMap<UUID, TpaRequest> targetMap = incomingRequests.computeIfAbsent(targetUuid, k -> new LinkedHashMap<>());
        if (targetMap.containsKey(senderUuid)) {
            MessageUtil.sendWarn(sender, "Kamu sudah memiliki permintaan teleport yang aktif ke " + target.getName() + ".");
            return;
        }

        BukkitTask expireTask = Bukkit.getScheduler().runTaskLater(plugin, () -> {
            TpaRequest removed = removeRequest(targetUuid, senderUuid);
            if (removed != null) {
                Player s = Bukkit.getPlayer(senderUuid);
                Player t = Bukkit.getPlayer(targetUuid);
                if (s != null && s.isOnline()) {
                    MessageUtil.sendWarn(s, "Permintaan teleport ke <yellow>" + (t != null ? t.getName() : "pemain") + "</yellow> telah kedaluwarsa.");
                }
                if (t != null && t.isOnline()) {
                    MessageUtil.sendWarn(t, "Permintaan teleport dari <yellow>" + (s != null ? s.getName() : "pemain") + "</yellow> telah kedaluwarsa.");
                }
            }
        }, TIMEOUT_TICKS);

        targetMap.put(senderUuid, new TpaRequest(senderUuid, targetUuid, type, expireTask));

        if (type == TpaType.TPA) {
            MessageUtil.sendSuccess(sender, "Permintaan teleport ke <yellow>" + target.getName() + "</yellow> telah dikirim. Berlaku 60 detik.");
        } else {
            MessageUtil.sendSuccess(sender, "Permintaan agar <yellow>" + target.getName() + "</yellow> teleport ke kamu telah dikirim. Berlaku 60 detik.");
        }

        String desc = (type == TpaType.TPA)
                ? "<yellow>" + sender.getName() + "</yellow> <gray>ingin teleport ke lokasimu.</gray>"
                : "<yellow>" + sender.getName() + "</yellow> <gray>memintamu teleport ke lokasinya.</gray>";

        Component acceptBtn = Component.text("[TERIMA]", NamedTextColor.GREEN, TextDecoration.BOLD)
                .clickEvent(ClickEvent.runCommand("/tpaccept " + sender.getName()))
                .hoverEvent(HoverEvent.showText(Component.text("Klik untuk menerima permintaan", NamedTextColor.GREEN)));

        Component denyBtn = Component.text("[TOLAK]", NamedTextColor.RED, TextDecoration.BOLD)
                .clickEvent(ClickEvent.runCommand("/tpdeny " + sender.getName()))
                .hoverEvent(HoverEvent.showText(Component.text("Klik untuk menolak permintaan", NamedTextColor.RED)));

        target.sendMessage(MM.deserialize(desc));
        target.sendMessage(Component.text("  ")
                .append(acceptBtn)
                .append(Component.text("   "))
                .append(denyBtn)
                .append(Component.text(" (60 detik)", NamedTextColor.GRAY)));
    }

    public TpaRequest popLatestOrSpecific(UUID targetUuid, UUID specificSenderUuid) {
        LinkedHashMap<UUID, TpaRequest> targetMap = incomingRequests.get(targetUuid);
        if (targetMap == null || targetMap.isEmpty()) {
            return null;
        }

        UUID chosenSender = specificSenderUuid;
        if (chosenSender == null) {
            List<UUID> keys = new ArrayList<>(targetMap.keySet());
            chosenSender = keys.get(keys.size() - 1);
        }

        return removeRequest(targetUuid, chosenSender);
    }

    private TpaRequest removeRequest(UUID targetUuid, UUID senderUuid) {
        LinkedHashMap<UUID, TpaRequest> targetMap = incomingRequests.get(targetUuid);
        if (targetMap == null) return null;

        TpaRequest req = targetMap.remove(senderUuid);
        if (targetMap.isEmpty()) {
            incomingRequests.remove(targetUuid);
        }
        if (req != null && req.getExpireTask() != null && !req.getExpireTask().isCancelled()) {
            req.getExpireTask().cancel();
        }
        return req;
    }

    public void acceptRequest(Player target, String senderName) {
        UUID specificSender = null;
        if (senderName != null) {
            Player s = Bukkit.getPlayerExact(senderName);
            if (s == null) {
                MessageUtil.sendError(target, "Pemain '" + senderName + "' tidak ditemukan atau sedang offline.");
                return;
            }
            specificSender = s.getUniqueId();
        }

        TpaRequest req = popLatestOrSpecific(target.getUniqueId(), specificSender);
        if (req == null) {
            MessageUtil.sendWarn(target, "Tidak ada permintaan teleport yang aktif.");
            return;
        }

        Player sender = Bukkit.getPlayer(req.getSenderUuid());
        if (sender == null || !sender.isOnline()) {
            MessageUtil.sendError(target, "Pengirim permintaan sudah offline.");
            return;
        }

        if (req.getType() == TpaType.TPA) {
            sender.teleport(target.getLocation());
            MessageUtil.sendSuccess(sender, "Teleport ke <yellow>" + target.getName() + "</yellow> diterima!");
            MessageUtil.sendSuccess(target, "Kamu menerima permintaan teleport dari <yellow>" + sender.getName() + "</yellow>.");
        } else {
            target.teleport(sender.getLocation());
            MessageUtil.sendSuccess(target, "Kamu teleport ke <yellow>" + sender.getName() + "</yellow>.");
            MessageUtil.sendSuccess(sender, "<yellow>" + target.getName() + "</yellow> menerima permintaan tpahere kamu!");
        }
    }

    public void denyRequest(Player target, String senderName) {
        UUID specificSender = null;
        if (senderName != null) {
            Player s = Bukkit.getPlayerExact(senderName);
            if (s != null) {
                specificSender = s.getUniqueId();
            }
        }

        TpaRequest req = popLatestOrSpecific(target.getUniqueId(), specificSender);
        if (req == null) {
            MessageUtil.sendWarn(target, "Tidak ada permintaan teleport yang aktif.");
            return;
        }

        Player sender = Bukkit.getPlayer(req.getSenderUuid());
        MessageUtil.sendWarn(target, "Kamu menolak permintaan teleport dari <yellow>" + (sender != null ? sender.getName() : "pemain") + "</yellow>.");
        if (sender != null && sender.isOnline()) {
            MessageUtil.sendError(sender, "<yellow>" + target.getName() + "</yellow> menolak permintaan teleport kamu.");
        }
    }

    public void cancelOutgoing(Player sender) {
        UUID senderUuid = sender.getUniqueId();
        boolean found = false;

        for (UUID targetUuid : new ArrayList<>(incomingRequests.keySet())) {
            TpaRequest removed = removeRequest(targetUuid, senderUuid);
            if (removed != null) {
                found = true;
                Player target = Bukkit.getPlayer(targetUuid);
                if (target != null && target.isOnline()) {
                    MessageUtil.sendWarn(target, "<yellow>" + sender.getName() + "</yellow> membatalkan permintaan teleport.");
                }
            }
        }

        if (found) {
            MessageUtil.sendSuccess(sender, "Permintaan teleport yang kamu kirim telah dibatalkan.");
        } else {
            MessageUtil.sendWarn(sender, "Kamu tidak memiliki permintaan teleport aktif untuk dibatalkan.");
        }
    }

    public List<String> getIncomingSenderNames(UUID targetUuid) {
        LinkedHashMap<UUID, TpaRequest> targetMap = incomingRequests.get(targetUuid);
        if (targetMap == null || targetMap.isEmpty()) {
            return List.of();
        }
        List<String> names = new ArrayList<>();
        for (UUID senderUuid : targetMap.keySet()) {
            Player p = Bukkit.getPlayer(senderUuid);
            if (p != null && p.isOnline()) {
                names.add(p.getName());
            }
        }
        return names;
    }

    public void handleQuit(Player player) {
        UUID uuid = player.getUniqueId();
        LinkedHashMap<UUID, TpaRequest> incoming = incomingRequests.remove(uuid);
        if (incoming != null) {
            for (TpaRequest req : incoming.values()) {
                if (req.getExpireTask() != null) req.getExpireTask().cancel();
            }
        }
        for (UUID targetUuid : new ArrayList<>(incomingRequests.keySet())) {
            removeRequest(targetUuid, uuid);
        }
    }

    public void clearAll() {
        for (LinkedHashMap<UUID, TpaRequest> map : incomingRequests.values()) {
            for (TpaRequest req : map.values()) {
                if (req.getExpireTask() != null) req.getExpireTask().cancel();
            }
        }
        incomingRequests.clear();
        disabledPlayers.clear();
    }
}
