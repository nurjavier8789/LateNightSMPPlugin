package id.my.nurjavier1660.LNSMPPlugin.managers;

import java.io.File;
import java.io.IOException;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;

import id.my.nurjavier1660.LNSMPPlugin.LNSMPPlugin;
import id.my.nurjavier1660.LNSMPPlugin.utils.MessageUtil;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;

public class MailManager {
    public static final String PERM_MOD_GROUP = "lnsmpp.mail.group.mod";
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final NumberFormat IDR_FMT = NumberFormat.getIntegerInstance(Locale.forLanguageTag("id-ID"));

    public record MailReward(String type, String idOrMaterial, double amount) {}

    public record MailEntry(
            String id,
            String title,
            String sender,
            String date,
            String message,
            List<MailReward> rewards,
            boolean read,
            boolean claimed,
            long createdAt
    ) {
        public boolean hasRewards() {
            return rewards != null && !rewards.isEmpty();
        }
    }

    public record CreateResult(boolean success, String message, int sentCount) {}

    private final JavaPlugin plugin;
    private final File mailFolder;
    private final File draftFolder;
    private final Map<UUID, Map<String, Long>> pendingDeletes = new HashMap<>();

    public MailManager(JavaPlugin plugin) {
        this.plugin = plugin;
        this.mailFolder = new File(plugin.getDataFolder(), "mail");
        this.draftFolder = new File(mailFolder, "draft");
        if (!draftFolder.exists()) {
            draftFolder.mkdirs();
        }
        createDefaultDraftIfMissing();
    }

    private void createDefaultDraftIfMissing() {
        File defaultFile = new File(draftFolder, "default.yml");
        if (defaultFile.exists()) return;

        YamlConfiguration cfg = new YamlConfiguration();
        cfg.set("id", "");
        cfg.set("title", "Contoh Pesan");
        cfg.set("sender", "Admin");
        cfg.set("target", List.of("all"));
        cfg.set("message", "Halo! Ini adalah isi pesan contoh dari file mail/draft/default.yml.");

        List<Object> rewards = new ArrayList<>();
        Map<String, Object> money = new HashMap<>();
        money.put("type", "money");
        money.put("amount", 100000);
        rewards.add(money);

        Map<String, Object> item = new HashMap<>();
        item.put("type", "item");
        item.put("material", "DIAMOND");
        item.put("amount", 5);
        rewards.add(item);

        cfg.set("rewards", rewards);
        try {
            cfg.save(defaultFile);
        } catch (IOException e) {
            plugin.getLogger().severe("Gagal membuat contoh mail/draft/default.yml: " + e.getMessage());
        }
    }

    private File getPlayerFile(UUID uuid) {
        return new File(mailFolder, uuid.toString() + ".yml");
    }

    private YamlConfiguration loadPlayerConfig(UUID uuid) {
        File file = getPlayerFile(uuid);
        return file.exists() ? YamlConfiguration.loadConfiguration(file) : new YamlConfiguration();
    }

    private void savePlayerConfig(UUID uuid, YamlConfiguration config) {
        try {
            if (!mailFolder.exists()) mailFolder.mkdirs();
            config.save(getPlayerFile(uuid));
        } catch (IOException e) {
            plugin.getLogger().severe("Gagal menyimpan mail untuk UUID " + uuid + ": " + e.getMessage());
        }
    }

    public List<String> getDraftNames() {
        File[] files = draftFolder.listFiles((dir, name) -> name.endsWith(".yml"));
        if (files == null) return List.of();
        List<String> names = new ArrayList<>();
        for (File f : files) {
            names.add(f.getName().replace(".yml", ""));
        }
        names.sort(String::compareToIgnoreCase);
        return names;
    }

    public CreateResult createFromDraft(String draftName, String fallbackSender) {
        String cleanName = (draftName == null || draftName.isBlank()) ? "default" : draftName.replace(".yml", "");
        File draftFile = new File(draftFolder, cleanName + ".yml");
        if (!draftFile.exists()) {
            return new CreateResult(false, "File draft <yellow>mail/draft/" + cleanName + ".yml</yellow> tidak ditemukan.", 0);
        }

        YamlConfiguration draft = YamlConfiguration.loadConfiguration(draftFile);
        String id = draft.getString("id", "").trim();
        if (id.isEmpty()) {
            id = "mail_" + System.currentTimeMillis();
        }
        id = id.toLowerCase().replaceAll("[^a-z0-9_\\-]", "_");

        String title = draft.getString("title", "Tanpa Judul");
        String sender = draft.getString("sender", fallbackSender);
        if (sender == null || sender.isBlank()) sender = fallbackSender;
        String message = draft.getString("message", "");
        String date = LocalDate.now().format(DATE_FMT);
        long now = System.currentTimeMillis();

        List<Map<?,?>> rawRewards = draft.getMapList("rewards");
        List<Object> serializedRewards = new ArrayList<>();
        for (Map<?, ?> map : rawRewards) {
            Map<String, Object> copy = new HashMap<>();
            for (Map.Entry<?, ?> entry : map.entrySet()) {
                copy.put(String.valueOf(entry.getKey()), entry.getValue());
            }
            serializedRewards.add(copy);
        }

        List<String> targets = draft.getStringList("target");
        if (targets.isEmpty()) {
            String single = draft.getString("target", "");
            if (!single.isBlank()) targets = List.of(single);
        }

        Set<UUID> recipients = resolveTargets(targets);
        if (recipients.isEmpty()) {
            return new CreateResult(false, "Tidak ada target pemain valid yang ditemukan di draft.", 0);
        }

        for (UUID uuid : recipients) {
            YamlConfiguration pCfg = loadPlayerConfig(uuid);
            String path = "mails." + id;
            pCfg.set(path + ".title", title);
            pCfg.set(path + ".sender", sender);
            pCfg.set(path + ".date", date);
            pCfg.set(path + ".message", message);
            pCfg.set(path + ".rewards", serializedRewards);
            pCfg.set(path + ".read", false);
            pCfg.set(path + ".claimed", serializedRewards.isEmpty());
            pCfg.set(path + ".createdAt", now);
            savePlayerConfig(uuid, pCfg);

            Player online = Bukkit.getPlayer(uuid);
            if (online != null && online.isOnline()) {
                MessageUtil.sendSuccess(online, "Kamu menerima mail baru: <yellow>" + title + "</yellow>! Ketik <yellow>/mail</yellow> untuk membaca.");
            }
        }

        return new CreateResult(true, "Mail <yellow>" + id + "</yellow> berhasil dikirim ke <yellow>" + recipients.size() + "</yellow> pemain.", recipients.size());
    }

    private Set<UUID> resolveTargets(List<String> targets) {
        Set<UUID> result = new LinkedHashSet<>();
        for (String raw : targets) {
            String t = raw.trim();
            if (t.isEmpty()) continue;

            if (t.equalsIgnoreCase("all")) {
                for (Player online : Bukkit.getOnlinePlayers()) {
                    result.add(online.getUniqueId());
                }
                for (OfflinePlayer offline : Bukkit.getOfflinePlayers()) {
                    if (offline.hasPlayedBefore()) {
                        result.add(offline.getUniqueId());
                    }
                }
            } else if (t.equalsIgnoreCase("mod")) {
                for (Player online : Bukkit.getOnlinePlayers()) {
                    if (online.hasPermission(PERM_MOD_GROUP)) {
                        result.add(online.getUniqueId());
                    }
                }
            } else {
                Player online = Bukkit.getPlayerExact(t);
                if (online != null) {
                    result.add(online.getUniqueId());
                } else {
                    OfflinePlayer offline = Bukkit.getOfflinePlayerIfCached(t);
                    if (offline != null) {
                        result.add(offline.getUniqueId());
                    }
                }
            }
        }
        return result;
    }

    public List<MailEntry> getMails(UUID uuid) {
        YamlConfiguration cfg = loadPlayerConfig(uuid);
        ConfigurationSection section = cfg.getConfigurationSection("mails");
        if (section == null) return List.of();

        List<MailEntry> list = new ArrayList<>();
        for (String id : section.getKeys(false)) {
            MailEntry entry = parseEntry(id, section.getConfigurationSection(id));
            if (entry != null) list.add(entry);
        }
        list.sort(Comparator.comparingLong(MailEntry::createdAt).reversed());
        return list;
    }

    public MailEntry getMail(UUID uuid, String id) {
        YamlConfiguration cfg = loadPlayerConfig(uuid);
        ConfigurationSection sec = cfg.getConfigurationSection("mails." + id.toLowerCase());
        return parseEntry(id.toLowerCase(), sec);
    }

    private MailEntry parseEntry(String id, ConfigurationSection sec) {
        if (sec == null) return null;
        String title = sec.getString("title", "Tanpa Judul");
        String sender = sec.getString("sender", "Admin");
        String date = sec.getString("date", "-");
        String message = sec.getString("message", "");
        boolean read = sec.getBoolean("read", false);
        boolean claimed = sec.getBoolean("claimed", false);
        long createdAt = sec.getLong("createdAt", 0L);

        List<MailReward> rewards = new ArrayList<>();
        for (Map<?, ?> map : sec.getMapList("rewards")) {
            String type = map.get("type") != null ? String.valueOf(map.get("type")).toLowerCase() : "";
            double amount = map.get("amount") instanceof Number n ? n.doubleValue() : 1.0;
            String idOrMat = "";
            if (type.equals("item") && map.get("material") != null) {
                idOrMat = String.valueOf(map.get("material"));
            } else if (type.equals("specialitem") && map.get("id") != null) {
                idOrMat = String.valueOf(map.get("id"));
            }
            if (!type.isEmpty()) {
                rewards.add(new MailReward(type, idOrMat, amount));
            }
        }
        return new MailEntry(id, title, sender, date, message, rewards, read, claimed, createdAt);
    }

    public void markAsRead(UUID uuid, String id) {
        YamlConfiguration cfg = loadPlayerConfig(uuid);
        String path = "mails." + id.toLowerCase();
        if (!cfg.contains(path)) return;
        cfg.set(path + ".read", true);
        savePlayerConfig(uuid, cfg);
    }

    public void openMailBook(Player player, MailEntry entry) {
        markAsRead(player.getUniqueId(), entry.id());

        ItemStack book = new ItemStack(Material.WRITTEN_BOOK);
        org.bukkit.inventory.meta.BookMeta meta = (org.bukkit.inventory.meta.BookMeta) book.getItemMeta();
        meta.setTitle(entry.title());
        meta.setAuthor(entry.sender());

        Component page1 = Component.text(entry.title() + "\n\n", NamedTextColor.BLACK, TextDecoration.BOLD)
                .append(Component.text(entry.message(), NamedTextColor.DARK_GRAY).decoration(TextDecoration.BOLD, false));
        meta.addPages(page1);

        if (entry.hasRewards()) {
            Component page2 = Component.text("Hadiah:\n", NamedTextColor.BLACK, TextDecoration.BOLD);
            for (MailReward reward : entry.rewards()) {
                page2 = page2.append(Component.text("- " + formatRewardLabel(reward) + "\n", NamedTextColor.DARK_GRAY).decoration(TextDecoration.BOLD, false));
            }
            page2 = page2.append(Component.text("\n"));

            if (entry.claimed()) {
                page2 = page2.append(Component.text("> Hadiah Diambil", NamedTextColor.GRAY, TextDecoration.BOLD));
            } else {
                page2 = page2.append(Component.text("> Ambil Hadiah", NamedTextColor.DARK_GREEN, TextDecoration.BOLD)
                        .clickEvent(ClickEvent.runCommand("/mail claim " + entry.id()))
                        .hoverEvent(HoverEvent.showText(Component.text("Klik untuk mengklaim hadiah", NamedTextColor.GREEN))));
            }
            meta.addPages(page2);
        }

        book.setItemMeta(meta);
        player.openBook(book);
    }

    private String formatRewardLabel(MailReward reward) {
        return switch (reward.type()) {
            case "money" -> "Rp" + IDR_FMT.format((long) reward.amount());
            case "specialitem" -> ((int) reward.amount()) + "x " + reward.idOrMaterial();
            case "item" -> ((int) reward.amount()) + "x " + reward.idOrMaterial();
            default -> reward.type();
        };
    }

    public boolean claimMail(Player player, String id) {
        UUID uuid = player.getUniqueId();
        MailEntry entry = getMail(uuid, id);
        if (entry == null) {
            MessageUtil.sendError(player, "Mail '<yellow>" + id + "</yellow>' tidak ditemukan.");
            return false;
        }
        if (!entry.hasRewards()) {
            MessageUtil.sendWarn(player, "Mail ini tidak memiliki hadiah.");
            return false;
        }
        if (entry.claimed()) {
            MessageUtil.sendWarn(player, "Hadiah dari mail ini sudah pernah kamu ambil.");
            return false;
        }

        List<ItemStack> itemsToGive = new ArrayList<>();
        long moneyToGive = 0;

        for (MailReward r : entry.rewards()) {
            switch (r.type()) {
                case "money" -> moneyToGive += r.amount();
                case "item" -> {
                    Material mat = Material.matchMaterial(r.idOrMaterial());
                    if (mat != null) {
                        itemsToGive.add(new ItemStack(mat, Math.max(1, (int) r.amount())));
                    }
                }
                case "specialitem" -> {
                    if (plugin instanceof LNSMPPlugin ln && ln.getSpecialItemManager() != null) {
                        ItemStack special = ln.getSpecialItemManager().getByName(r.idOrMaterial());
                        if (special != null) {
                            special.setAmount(Math.max(1, (int) r.amount()));
                            itemsToGive.add(special);
                        }
                    }
                }
            }
        }

        int emptySlots = 0;
        for (ItemStack slot : player.getInventory().getStorageContents()) {
            if (slot == null || slot.getType().isAir()) emptySlots++;
        }
        if (itemsToGive.size() > emptySlots) {
            MessageUtil.sendError(player, "Inventory kamu penuh! Kosongkan minimal <yellow>" + itemsToGive.size() + "</yellow> slot untuk mengambil hadiah.");
            return false;
        }

        YamlConfiguration cfg = loadPlayerConfig(uuid);
        cfg.set("mails." + entry.id() + ".claimed", true);
        cfg.set("mails." + entry.id() + ".read", true);
        savePlayerConfig(uuid, cfg);

        if (moneyToGive > 0 && plugin instanceof LNSMPPlugin ln && ln.getEconomyManager() != null) {
            ln.getEconomyManager().addBalance(player.getUniqueId(), moneyToGive);
        }
        for (ItemStack item : itemsToGive) {
            player.getInventory().addItem(item);
        }

        MessageUtil.sendSuccess(player, "Hadiah dari mail <yellow>" + entry.title() + "</yellow> berhasil diambil!");
        return true;
    }

    public int claimAll(Player player) {
        int count = 0;
        for (MailEntry entry : getMails(player.getUniqueId())) {
            if (entry.hasRewards() && !entry.claimed()) {
                if (claimMail(player, entry.id())) {
                    count++;
                }
            }
        }
        if (count == 0) {
            MessageUtil.sendWarn(player, "Tidak ada hadiah yang bisa diklaim.");
        }
        return count;
    }

    public boolean deleteMail(UUID uuid, String id) {
        YamlConfiguration cfg = loadPlayerConfig(uuid);
        String path = "mails." + id.toLowerCase();
        if (!cfg.contains(path)) return false;
        cfg.set(path, null);
        savePlayerConfig(uuid, cfg);
        return true;
    }

    public int deleteAllById(String id) {
        String cleanId = id.toLowerCase();
        File[] files = mailFolder.listFiles((dir, name) -> name.endsWith(".yml"));
        if (files == null) return 0;

        int removed = 0;
        for (File file : files) {
            YamlConfiguration cfg = YamlConfiguration.loadConfiguration(file);
            String path = "mails." + cleanId;
            if (cfg.contains(path)) {
                cfg.set(path, null);
                try {
                    cfg.save(file);
                    removed++;
                } catch (IOException ignored) {}
            }
        }
        return removed;
    }

    public boolean needsDeleteConfirmation(UUID uuid, MailEntry entry) {
        long now = System.currentTimeMillis();
        Map<String, Long> map = pendingDeletes.computeIfAbsent(uuid, k -> new HashMap<>());
        Long expire = map.get(entry.id());
        if (expire != null && expire > now) {
            map.remove(entry.id());
            return false;
        }
        map.put(entry.id(), now + 5000L);
        return true;
    }

    public int countUnreadOrUnclaimed(UUID uuid) {
        int count = 0;
        for (MailEntry entry : getMails(uuid)) {
            if (!entry.read() || (entry.hasRewards() && !entry.claimed())) {
                count++;
            }
        }
        return count;
    }
}
