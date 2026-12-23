package id.my.nurjavier1660.LNSMPPlugin.managers;

import java.util.List;

import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.Damageable;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import id.my.nurjavier1660.LNSMPPlugin.LNSMPPlugin;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextDecoration;

public class SpecialItemManager {
    private final NamespacedKey KEY_SPECIAL_ITEM;
    public static final String ID_TREECAPICATOR = "treecapicator";
    public static final int DIAMOND_AXE_DURABILITY = 1561;

    public SpecialItemManager(LNSMPPlugin plugin) {
        this.KEY_SPECIAL_ITEM = new NamespacedKey(plugin, "special_item");
    }

    public ItemStack createTreecapicator() {
        ItemStack axe = new ItemStack(Material.GOLDEN_AXE);
        ItemMeta meta = axe.getItemMeta();

        if (meta != null) {
            meta.displayName(Component.text("Treecapicator", NamedTextColor.GREEN)
                    .decoration(TextDecoration.ITALIC, false));

            meta.lore(List.of(
                    Component.text("Menebang seluruh batang pohon", NamedTextColor.GRAY)
                            .decoration(TextDecoration.ITALIC, false),
                    Component.text("sekaligus saat menghancurkan 1 log.", NamedTextColor.GRAY)
                            .decoration(TextDecoration.ITALIC, false),
                    Component.text(" "),
                    Component.text("UNCOMMON AXE", NamedTextColor.GREEN, TextDecoration.BOLD)
                            .decoration(TextDecoration.ITALIC, false)
            ));

            if (meta instanceof Damageable damageable) {
                damageable.setMaxDamage(DIAMOND_AXE_DURABILITY);
                damageable.setDamage(0);
            }

            meta.getPersistentDataContainer().set(KEY_SPECIAL_ITEM, PersistentDataType.STRING, ID_TREECAPICATOR);
            axe.setItemMeta(meta);
        }

        return axe;
    }

    public boolean isTreecapicator(ItemStack item) {
        if (item == null || item.getType() != Material.GOLDEN_AXE) {
            return false;
        }
        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return false;
        }
        String value = meta.getPersistentDataContainer().get(KEY_SPECIAL_ITEM, PersistentDataType.STRING);
        return ID_TREECAPICATOR.equals(value);
    }

    public ItemStack getByName(String name) {
        if (ID_TREECAPICATOR.equalsIgnoreCase(name)) {
            return createTreecapicator();
        }
        return null;
    }

    public List<String> getItemNames() {
        return List.of(ID_TREECAPICATOR);
    }
}
