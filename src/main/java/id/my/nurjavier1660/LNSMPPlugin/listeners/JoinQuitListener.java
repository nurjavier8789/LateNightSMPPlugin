package id.my.nurjavier1660.LNSMPPlugin.listeners;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import id.my.nurjavier1660.LNSMPPlugin.LNSMPPlugin;
import id.my.nurjavier1660.LNSMPPlugin.managers.FlyManager;
import id.my.nurjavier1660.LNSMPPlugin.managers.TpaManager;
import id.my.nurjavier1660.LNSMPPlugin.managers.VanishManager;
import net.kyori.adventure.text.minimessage.MiniMessage;

public class JoinQuitListener implements Listener {
    private VanishManager vanishManager;
    private FlyManager flyManager;
    private TpaManager tpaManager;

    private final MiniMessage mm = MiniMessage.miniMessage();
    private LNSMPPlugin plugin;

    public JoinQuitListener(LNSMPPlugin plugin, VanishManager vanishManager, FlyManager flyManager, TpaManager tpaManager) {
        this.vanishManager = vanishManager;
        this.flyManager = flyManager;
        this.tpaManager = tpaManager;
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();

        flyManager.handleJoin(event.getPlayer());

        if (vanishManager.isVanished(player)) {
            event.joinMessage(null);
            player.sendMessage(mm.deserialize("<gray>Kamu masih dimode </gray><green>Vanish</green><gray>.</gray>"));
        } else {
            if (!player.hasPlayedBefore()) {
                event.joinMessage(mm.deserialize(
                        "<green>[+]</green> <yellow>Welcome <white>" + player.getName() + "</white> to Late Night SMP Indonesia!</yellow>"
                ));
            } else {
                event.joinMessage(mm.deserialize(
                        "<green>[+]</green> <white>" + player.getName() + "</white> <gray>join server LNSMP!</gray>"
                ));
            }
        }

        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (player.isOnline()) {
                plugin.getCountdownManager().showBossBarsToPlayer(player);
            }
        }, 20L);
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPlayerQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();

        tpaManager.handleQuit(event.getPlayer());

        if (vanishManager.isVanished(event.getPlayer())) {
            event.quitMessage(null);
        } else {
            event.quitMessage(mm.deserialize(
                    "<red>[-]</red> <white>" + player.getName() + "</white> <gray>left the server...</gray>"
            ));
        }
    }
}
