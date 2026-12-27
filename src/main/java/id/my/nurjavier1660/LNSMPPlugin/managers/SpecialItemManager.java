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
    public static final String ID_GRAPPLING_HOOK = "grappling_hook";
    public static final String ID_LEAF_BROOM = "leaf_broom";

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

    public ItemStack createGrapplingHook() {
        ItemStack rod = new ItemStack(Material.FISHING_ROD);
        ItemMeta meta = rod.getItemMeta();

        if (meta != null) {
            meta.displayName(Component.text("Grappling Hook", NamedTextColor.GREEN)
                    .decoration(TextDecoration.ITALIC, false));

            meta.lore(List.of(
                    Component.text("Travel around in style using", NamedTextColor.GRAY)
                            .decoration(TextDecoration.ITALIC, false),
                    Component.text("this Grappling Hook.", NamedTextColor.GRAY)
                            .decoration(TextDecoration.ITALIC, false),
                    Component.text(" "),
                    Component.text("Cooldown: ", NamedTextColor.DARK_GRAY)
                            .append(Component.text("2s", NamedTextColor.GREEN))
                            .decoration(TextDecoration.ITALIC, false),
                    Component.text("UNCOMMON", NamedTextColor.GREEN, TextDecoration.BOLD)
                            .decoration(TextDecoration.ITALIC, false)
            ));

            meta.setUnbreakable(true);

            meta.getPersistentDataContainer().set(KEY_SPECIAL_ITEM, PersistentDataType.STRING, ID_GRAPPLING_HOOK);
            rod.setItemMeta(meta);
        }

        return rod;
    }

    public ItemStack createLeafBroom() {
        ItemStack broom = new ItemStack(Material.BRUSH);
        ItemMeta meta = broom.getItemMeta();

        if (meta != null) {
            meta.displayName(Component.text("Leaf Broom", NamedTextColor.GREEN)
                    .decoration(TextDecoration.ITALIC, false));

            meta.lore(List.of(
                    Component.text("Ability: Sweep ", NamedTextColor.GOLD)
                            .append(Component.text("RIGHT CLICK", NamedTextColor.YELLOW, TextDecoration.BOLD))
                            .decoration(TextDecoration.ITALIC, false),
                    Component.text("Menyapu dan menghapus seluruh", NamedTextColor.GRAY)
                            .decoration(TextDecoration.ITALIC, false),
                    Component.text("Leaf Litter di sekitar dalam radius 8 blok.", NamedTextColor.GRAY)
                            .decoration(TextDecoration.ITALIC, false),
                    Component.text(" "),
                    Component.text("Cooldown: ", NamedTextColor.DARK_GRAY)
                            .append(Component.text("1s", NamedTextColor.GREEN))
                            .decoration(TextDecoration.ITALIC, false),
                    Component.text("UNCOMMON", NamedTextColor.GREEN, TextDecoration.BOLD)
                            .decoration(TextDecoration.ITALIC, false)
            ));

            meta.setUnbreakable(true);
            meta.getPersistentDataContainer().set(KEY_SPECIAL_ITEM, PersistentDataType.STRING, ID_LEAF_BROOM);
            broom.setItemMeta(meta);
        }

        return broom;
    }

    public boolean isLeafBroom(ItemStack item) {
        return isSpecialItem(item, ID_LEAF_BROOM);
    }

    public boolean isSpecialItem(ItemStack item, String expectedId) {
        if (item == null || item.getType().isAir()) {
            return false;
        }
        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return false;
        }
        String value = meta.getPersistentDataContainer().get(KEY_SPECIAL_ITEM, PersistentDataType.STRING);
        return expectedId.equals(value);
    }

    public boolean isGrapplingHook(ItemStack item) {
        return isSpecialItem(item, ID_GRAPPLING_HOOK);
    }

    public ItemStack getByName(String name) {
        return switch (name.toLowerCase()) {
            case ID_TREECAPICATOR -> createTreecapicator();
            case ID_GRAPPLING_HOOK -> createGrapplingHook();
            case ID_LEAF_BROOM -> createLeafBroom();
            default -> null;
        };
    }

    public List<String> getItemNames() {
        return List.of(ID_TREECAPICATOR, ID_GRAPPLING_HOOK, ID_LEAF_BROOM);
    }
}
