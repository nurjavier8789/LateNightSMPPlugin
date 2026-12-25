package id.my.nurjavier1660.LNSMPPlugin.listeners;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;

import id.my.nurjavier1660.LNSMPPlugin.managers.ChatChannelManager;
import id.my.nurjavier1660.LNSMPPlugin.managers.ChatChannelManager.Channel;
import id.my.nurjavier1660.LNSMPPlugin.managers.RoleManager;
import io.papermc.paper.chat.ChatRenderer;
import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.audience.Audience;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;

public class ChatListener implements Listener, ChatRenderer {

    private final RoleManager roleManager;
    private final ChatChannelManager channelManager;
    private final MiniMessage miniMessage = MiniMessage.miniMessage();

    public ChatListener(RoleManager roleManager, ChatChannelManager channelManager) {
        this.roleManager = roleManager;
        this.channelManager = channelManager;
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onChat(AsyncChatEvent event) {
        Player sender = event.getPlayer();
        Channel channel = channelManager.getChannel(sender);

        // Jika permission mod dicabut, otomatis kembalikan ke channel WORLD
        if (!channelManager.canUseChannel(sender, channel)) {
            channel = Channel.WORLD;
            channelManager.setChannel(sender, Channel.WORLD);
        }

        String plainMessage = PlainTextComponentSerializer.plainText().serialize(event.message());
        event.setCancelled(true);

        sendChannelMessage(sender, channel, plainMessage, false);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        channelManager.removePlayer(event.getPlayer());
    }

    public void sendChannelMessage(Player sender, Channel channel, String message, boolean isShout) {
        String rawPrefix = roleManager.getRolePrefix(sender.getUniqueId());

        Component prefixComponent = rawPrefix.isEmpty()
                ? Component.empty()
                : miniMessage.deserialize(rawPrefix);

        Component prefix = switch (channel) {
            case WORLD -> Component.text("WORLD> ", NamedTextColor.GREEN).append(prefixComponent);
            case GLOBAL -> isShout
                    ? Component.text("[SHOUT] ", NamedTextColor.GOLD).append(prefixComponent)
                    : prefixComponent;
            case MOD -> Component.text("MOD> ", NamedTextColor.LIGHT_PURPLE);
        };

        Component nameComp = sender.displayName()
                .colorIfAbsent(NamedTextColor.WHITE);

        Component fullMessage = prefix
                .append(nameComp)
                .append(Component.text(" » ", NamedTextColor.GRAY))
                .append(Component.text(message, NamedTextColor.WHITE));

        for (Player receiver : Bukkit.getOnlinePlayers()) {
            boolean shouldReceive = switch (channel) {
                case GLOBAL -> true;
                case MOD -> receiver.hasPermission(ChatChannelManager.MOD_PERM);
                case WORLD -> channelManager.isSameWorldGroup(sender.getWorld(), receiver.getWorld());
            };

            if (shouldReceive) {
                receiver.sendMessage(fullMessage);
            }
        }

        Bukkit.getConsoleSender().sendMessage(fullMessage);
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
