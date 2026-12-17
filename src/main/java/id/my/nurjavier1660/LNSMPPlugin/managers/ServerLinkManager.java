package id.my.nurjavier1660.LNSMPPlugin.managers;

import java.net.URI;
import java.util.Map;
import java.util.List;

import org.bukkit.Bukkit;
import org.bukkit.ServerLinks;
import org.bukkit.plugin.java.JavaPlugin;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;

public class ServerLinkManager {
    private final JavaPlugin plugin;
    private final MiniMessage miniMessage = MiniMessage.miniMessage();

    public ServerLinkManager(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    /**
     * Memuat ulang daftar Server Links dari config.yml dan menerapkannya ke server.
     */
    public void loadLinks() {
        ServerLinks serverLinks = Bukkit.getServerLinks();

        // 1. Bersihkan semua link yang pernah ditambahkan oleh plugin ini agar tidak ganda
        for (ServerLinks.ServerLink existing : List.copyOf(serverLinks.getLinks())) {
            serverLinks.removeLink(existing);
        }

        // 2. Baca list 'server-links' dari config.yml
        List<Map<?, ?>> linksList = plugin.getConfig().getMapList("server-links");
        int loadedCount = 0;

        for (Map<?, ?> entry : linksList) {
            Object rawUrl = entry.get("url");
            if (rawUrl == null) continue;

            URI uri;
            try {
                uri = URI.create(rawUrl.toString());
            } catch (IllegalArgumentException e) {
                plugin.getLogger().warning("URL Server Link tidak valid: " + rawUrl);
                continue;
            }

            // Cek apakah menggunakan 'type' bawaan atau 'label' kustom
            if (entry.containsKey("type") && entry.get("type") != null) {
                String typeName = entry.get("type").toString().toUpperCase();
                try {
                    ServerLinks.Type type = ServerLinks.Type.valueOf(typeName);
                    serverLinks.addLink(type, uri);
                    loadedCount++;
                } catch (IllegalArgumentException e) {
                    plugin.getLogger().warning("Tipe Server Link tidak dikenal: " + typeName);
                }
            } else if (entry.containsKey("label") && entry.get("label") != null) {
                String rawLabel = entry.get("label").toString();
                Component labelComponent = miniMessage.deserialize(rawLabel);
                serverLinks.addLink(labelComponent, uri);
                loadedCount++;
            }
        }

        plugin.getLogger().info("Berhasil memuat " + loadedCount + " Server Links.");
    }
}
