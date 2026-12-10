package id.my.nurjavier1660.LNSMPPlugin.listeners;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;

import id.my.nurjavier1660.LNSMPPlugin.managers.RoleManager;
import io.papermc.paper.chat.ChatRenderer;
import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.minimessage.MiniMessage;

public class ChatListener implements Listener, ChatRenderer {

    private final RoleManager roleManager;
    private final MiniMessage miniMessage = MiniMessage.miniMessage();

    public ChatListener(RoleManager roleManager) {
        this.roleManager = roleManager;
    }

    @EventHandler(priority = EventPriority.NORMAL, ignoreCancelled = true)
    public void onPlayerChat(AsyncChatEvent event) {
        event.renderer(this);
    }

    @Override
    public Component render(Player source, Component sourceDisplayName, Component message, Audience viewer) {
        String rawPrefix = roleManager.getRolePrefix(source.getUniqueId());

        Component prefixComponent = rawPrefix.isEmpty()
                ? Component.empty()
                : miniMessage.deserialize(rawPrefix);

        return prefixComponent
                .append(sourceDisplayName.colorIfAbsent(NamedTextColor.WHITE))
                .append(Component.text(" » ", NamedTextColor.WHITE))
                .append(message.colorIfAbsent(NamedTextColor.WHITE));
    }
    
}
