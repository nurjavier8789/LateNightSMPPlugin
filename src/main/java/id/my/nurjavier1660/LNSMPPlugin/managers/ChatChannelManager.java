package id.my.nurjavier1660.LNSMPPlugin.managers;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import org.bukkit.World;
import org.bukkit.entity.Player;

public class ChatChannelManager {
    public static final String MOD_PERM = "lnsmpp.chat.mod";

    public enum Channel {
        WORLD,
        GLOBAL,
        MOD;

        public static Channel fromString(String input) {
            if (input == null) return null;
            return switch (input.toLowerCase()) {
                case "world", "w", "local" -> WORLD;
                case "global", "g", "all" -> GLOBAL;
                case "mod", "m", "staff" -> MOD;
                default -> null;
            };
        }
    }

    private final Map<UUID, Channel> playerChannels = new HashMap<>();

    public Channel getChannel(Player player) {
        return playerChannels.getOrDefault(player.getUniqueId(), Channel.WORLD);
    }

    public void setChannel(Player player, Channel channel) {
        playerChannels.put(player.getUniqueId(), channel);
    }

    public boolean canUseChannel(Player player, Channel channel) {
        if (channel == Channel.MOD) {
            return player.hasPermission(MOD_PERM);
        }
        return true;
    }

    public void removePlayer(Player player) {
        playerChannels.remove(player.getUniqueId());
    }

    public boolean isSameWorldGroup(World senderWorld, World receiverWorld) {
        if (senderWorld.equals(receiverWorld)) {
            return true;
        }
        String senderGroup = getWorldGroupName(senderWorld.getName());
        String receiverGroup = getWorldGroupName(receiverWorld.getName());
        return senderGroup.equals(receiverGroup);
    }

    private String getWorldGroupName(String worldName) {
        String lower = worldName.toLowerCase();
        if (lower.endsWith("_nether")) {
            return lower.substring(0, lower.length() - "_nether".length());
        }
        if (lower.endsWith("_the_end")) {
            return lower.substring(0, lower.length() - "_the_end".length());
        }
        return lower;
    }
}
