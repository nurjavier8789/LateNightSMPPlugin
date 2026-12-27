package id.my.nurjavier1660.LNSMPPlugin.utils;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import id.my.nurjavier1660.LNSMPPlugin.managers.RoleManager;
import id.my.nurjavier1660.LNSMPPlugin.managers.CountdownManager;
import id.my.nurjavier1660.LNSMPPlugin.managers.DeathManager;
import id.my.nurjavier1660.LNSMPPlugin.managers.EconomyManager;

public class PlaceholderUtil {
    private final RoleManager roleManager;
    private final DeathManager deathManager;
    private final EconomyManager economyManager;
    private final CountdownManager countdownManager;

    public PlaceholderUtil(RoleManager roleManager, DeathManager deathManager, EconomyManager economyManager, CountdownManager countdownManager) {
        this.roleManager = roleManager;
        this.deathManager = deathManager;
        this.economyManager = economyManager;
        this.countdownManager = countdownManager;
    }

    public String parse(Player player, String text) {
        if (text == null || text.isEmpty()) {
            return "";
        }

        return text
                .replace("%player%", player.getName())
                .replace("%role%", roleManager.getPlayerRole(player.getUniqueId()).toUpperCase())
                .replace("%role_prefix%", roleManager.getRolePrefix(player.getUniqueId()))
                .replace("%online%", String.valueOf(Bukkit.getOnlinePlayers().size()))
                .replace("%max_players%", String.valueOf(Bukkit.getMaxPlayers()))
                .replace("%ping%", formatPing(player.getPing()))
                .replace("%ingame_time%", formatInGameTime(player.getWorld().getTime()))
                .replace("%death_count%", String.valueOf(deathManager.getDeaths(player.getUniqueId())))
                .replace("%balance%", economyManager.getFormattedBalance(player.getUniqueId()))
                .replace("%countdown%", countdownManager.getPlaceholderTime())
                .replace("%countdown_name%", countdownManager.getPlaceholderName());
    }

    private String formatPing(int ping) {
        if (ping < 60) {
            return "<green>" + ping + "ms</green>";
        } else if (ping < 120) {
            return "<yellow>" + ping + "ms</yellow>";
        } else if (ping < 200) {
            return "<gold>" + ping + "ms</gold>";
        } else {
            return "<red>" + ping + "ms</red>";
        }
    }

    private String formatInGameTime(long worldTime) {
        long adjusted = (worldTime + 6000) % 24000;
        int hours = (int) (adjusted / 1000);
        int minutes = (int) ((adjusted % 1000) * 60 / 1000);
        return String.format("%02d:%02d", hours, minutes);
    }
}
