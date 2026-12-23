package id.my.nurjavier1660.LNSMPPlugin.listeners;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;

import net.kyori.adventure.text.minimessage.MiniMessage;

public class JoinQuitListener implements Listener {
    private final MiniMessage mm = MiniMessage.miniMessage();

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();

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

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPlayerQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();

        event.quitMessage(mm.deserialize(
                "<red>[-]</red> <white>" + player.getName() + "</white> <gray>left the server...</gray>"
        ));
    }
}
