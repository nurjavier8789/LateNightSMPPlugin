package id.my.nurjavier1660.LNSMPPlugin.listeners;

import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.OfflinePlayer;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.Chest;
import org.bukkit.block.DoubleChest;
import org.bukkit.block.Sign;
import org.bukkit.block.data.type.WallSign;
import org.bukkit.block.sign.Side;
import org.bukkit.block.sign.SignSide;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.block.SignChangeEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryMoveItemEvent;
import org.bukkit.event.inventory.PrepareAnvilEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.MenuType;
import org.bukkit.inventory.meta.EnchantmentStorageMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.view.AnvilView;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;

import id.my.nurjavier1660.LNSMPPlugin.LNSMPPlugin;
import id.my.nurjavier1660.LNSMPPlugin.gui.AdminShopMenu;
import id.my.nurjavier1660.LNSMPPlugin.gui.ShopMenu;
import id.my.nurjavier1660.LNSMPPlugin.managers.EconomyManager;
import id.my.nurjavier1660.LNSMPPlugin.utils.MessageUtil;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;

public class ShopListener implements Listener {
    private final EconomyManager economyManager;

    private final NamespacedKey KEY_OWNER;
    private final NamespacedKey KEY_TYPE;
    private final NamespacedKey KEY_AMOUNT;
    private final NamespacedKey KEY_PRICE;
    private final NamespacedKey KEY_ITEM;
    private final NamespacedKey KEY_ITEM_DATA;
    private final NamespacedKey KEY_UNLIMITED;

    private enum EditMode { PRICE, AMOUNT, TRANSFER_OWNER }
    private record PendingEdit(Location signLocation, EditMode mode) {}

    private final Map<UUID, PendingEdit> pendingEdit = new HashMap<>();

    public ShopListener(LNSMPPlugin plugin, EconomyManager economyManager) {
        this.economyManager = economyManager;

        this.KEY_OWNER = new NamespacedKey(plugin, "shop_owner");
        this.KEY_TYPE = new NamespacedKey(plugin, "shop_type");
        this.KEY_AMOUNT = new NamespacedKey(plugin, "shop_amount");
        this.KEY_PRICE = new NamespacedKey(plugin, "shop_price");
        this.KEY_ITEM = new NamespacedKey(plugin, "shop_item");
        this.KEY_ITEM_DATA = new NamespacedKey(plugin, "shop_item_data");
        this.KEY_UNLIMITED = new NamespacedKey(plugin, "shop_unlimited");
    }

    @EventHandler
    public void onSignChange(SignChangeEvent event) {
        Player player = event.getPlayer();
        PlainTextComponentSerializer plain = PlainTextComponentSerializer.plainText();

        String line0 = event.line(0) != null ? plain.serialize(event.line(0)).trim() : "";
        boolean isAdminSign = line0.equalsIgnoreCase("[AdminShop]");
        if (!line0.equalsIgnoreCase("[Shop]") && !isAdminSign) {
            return;
        }
        if (isAdminSign && !player.hasPermission("lnsmpp.admin.shop.bypass")) {
            MessageUtil.sendError(player, "Kamu tidak memiliki izin untuk membuat Admin Shop!");
            return;
        }

        Block signBlock = event.getBlock();
        Chest chest = getAttachedChest(signBlock);
        if (chest == null) {
            MessageUtil.sendError(player, "Sign toko harus ditempelkan langsung di sisi sebuah Chest!");
            return;
        }

        String line1 = event.line(1) != null ? plain.serialize(event.line(1)).trim() : "";
        int amount;
        try {
            amount = Integer.parseInt(line1);
            if (amount <= 0 || amount > 64) {
                MessageUtil.sendError(player, "Jumlah item (baris 2) harus antara 1 sampai 64.");
                return;
            }
        } catch (NumberFormatException e) {
            MessageUtil.sendError(player, "Jumlah item (baris 2) harus berupa angka bulat.");
            return;
        }

        String line2 = event.line(2) != null ? plain.serialize(event.line(2)).trim().toUpperCase() : "";
        String[] priceParts = line2.split("\\s+");
        if (priceParts.length != 2 || (!priceParts[0].equals("B") && !priceParts[0].equals("S"))) {
            MessageUtil.sendError(player, "Format harga (baris 3) salah! Gunakan 'B <harga>' atau 'S <harga>'.");
            return;
        }

        String shopType = priceParts[0];
        long price;
        try {
            price = Long.parseLong(priceParts[1]);
            if (price <= 0) {
                MessageUtil.sendError(player, "Harga harus lebih dari Rp 0.");
                return;
            }
        } catch (NumberFormatException e) {
            MessageUtil.sendError(player, "Harga harus berupa angka bulat.");
            return;
        }

        String line3 = event.line(3) != null ? plain.serialize(event.line(3)).trim().toUpperCase().replace(" ", "_") : "";
        boolean isPending = line3.isEmpty() || line3.equals("?");
        ItemStack templateItem = null;

        if (!isPending) {
            Material material = Material.matchMaterial(line3);
            if (material == null || !material.isItem()) {
                MessageUtil.sendError(player, "Item '" + line3 + "' tidak valid! Kosongkan baris 4 untuk memilih item dengan klik sign.");
                return;
            }
            templateItem = new ItemStack(material, 1);
        }

        if (signBlock.getState() instanceof Sign sign) {
            PersistentDataContainer pdc = sign.getPersistentDataContainer();
            pdc.set(KEY_OWNER, PersistentDataType.STRING, player.getUniqueId().toString());
            pdc.set(KEY_TYPE, PersistentDataType.STRING, shopType);
            pdc.set(KEY_AMOUNT, PersistentDataType.INTEGER, amount);
            pdc.set(KEY_PRICE, PersistentDataType.LONG, price);
            if (isAdminSign) {
                pdc.set(KEY_UNLIMITED, PersistentDataType.BYTE, (byte) 1);
            }
            if (isPending) {
                pdc.set(KEY_ITEM, PersistentDataType.STRING, "PENDING");
            } else {
                pdc.set(KEY_ITEM, PersistentDataType.STRING, templateItem.getType().name());
                pdc.set(KEY_ITEM_DATA, PersistentDataType.STRING, serializeItem(templateItem));
            }
            sign.update();
        }

        String typeLabel = shopType.equals("B") ? "Beli: " : "Jual: ";
        NamedTextColor priceColor = shopType.equals("B") ? NamedTextColor.GREEN : NamedTextColor.GOLD;

        event.line(0, isAdminSign
                ? Component.text("[Admin Shop]", NamedTextColor.GOLD)
                : Component.text(player.getName(), NamedTextColor.AQUA));

        if (isPending) {
            event.line(1, Component.text(amount + "x ???", NamedTextColor.YELLOW));
            event.line(2, Component.text(typeLabel + economyManager.formatRupiah(price), priceColor));
            event.line(3, Component.text("Klik dgn item", NamedTextColor.LIGHT_PURPLE));
            MessageUtil.sendWarn(player, "Toko hampir siap! Klik kanan sign ini sambil memegang item yang ingin didaftarkan.");
        } else {
            int stock = countMatchingItems(chest.getInventory(), templateItem);
            event.line(1, Component.text(amount + "x " + getItemDisplayName(templateItem), NamedTextColor.YELLOW));
            event.line(2, Component.text(typeLabel + economyManager.formatRupiah(price), priceColor));
            event.line(3, isAdminSign ? formatUnlimitedStock() : formatStockComponent(stock, amount));
            MessageUtil.sendSuccess(player, "Toko berhasil dibuat untuk " + amount + "x " + getItemDisplayName(templateItem)
                    + " (" + typeLabel + economyManager.formatRupiah(price) + ").");
        }
    }

    @EventHandler
    public void onPlayerInteract(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) {
            return;
        }

        Block block = event.getClickedBlock();
        if (block == null || event.getAction() != Action.RIGHT_CLICK_BLOCK) {
            return;
        }

        Player player = event.getPlayer();

        if (block.getState() instanceof Chest) {
            Sign shopSign = getAttachedShopSign(block);
            if (shopSign != null) {
                UUID ownerId = getShopOwner(shopSign);
                if (ownerId != null && !ownerId.equals(player.getUniqueId())
                        && !player.hasPermission("lnsmpp.admin.shop.bypass")) {
                    event.setCancelled(true);
                    MessageUtil.sendError(player, "Kamu tidak bisa membuka peti toko milik orang lain!");
                }
            }
            return;
        }

        if (block.getState() instanceof Sign sign) {
            PersistentDataContainer pdc = sign.getPersistentDataContainer();
            if (!pdc.has(KEY_OWNER, PersistentDataType.STRING)) {
                return;
            }

            event.setCancelled(true);

            Chest chest = getAttachedChest(block);
            if (chest == null) {
                MessageUtil.sendError(player, "Peti toko tidak ditemukan!");
                return;
            }

            UUID ownerId = UUID.fromString(pdc.get(KEY_OWNER, PersistentDataType.STRING));
            String shopType = pdc.get(KEY_TYPE, PersistentDataType.STRING);
            int amount = pdc.getOrDefault(KEY_AMOUNT, PersistentDataType.INTEGER, 1);
            long price = pdc.getOrDefault(KEY_PRICE, PersistentDataType.LONG, 0L);
            String itemName = pdc.getOrDefault(KEY_ITEM, PersistentDataType.STRING, "PENDING");

            if ("PENDING".equals(itemName)) {
                if (!ownerId.equals(player.getUniqueId())) {
                    MessageUtil.sendWarn(player, "Toko ini belum selesai diatur oleh pemiliknya.");
                    return;
                }

                ItemStack handItem = player.getInventory().getItemInMainHand();
                if (handItem.getType().isAir()) {
                    MessageUtil.sendWarn(player, "Pegang item yang ingin dijual/dibeli di tangan utama, lalu klik kanan sign ini.");
                    return;
                }

                ItemStack templateItem = handItem.clone();
                templateItem.setAmount(1);

                pdc.set(KEY_ITEM, PersistentDataType.STRING, templateItem.getType().name());
                pdc.set(KEY_ITEM_DATA, PersistentDataType.STRING, serializeItem(templateItem));

                SignSide front = sign.getSide(Side.FRONT);
                front.line(1, Component.text(amount + "x " + getItemDisplayName(templateItem), NamedTextColor.YELLOW));
                if (isUnlimitedShop(sign)) {
                    front.line(3, formatUnlimitedStock());
                } else {
                    int stock = countMatchingItems(chest.getInventory(), templateItem);
                    front.line(3, formatStockComponent(stock, amount));
                }
                sign.update();

                String typeLabel = "B".equals(shopType) ? "Beli: " : "Jual: ";
                MessageUtil.sendSuccess(player, "Item toko berhasil diatur ke " + amount + "x "
                        + getItemDisplayName(templateItem) + " (" + typeLabel + economyManager.formatRupiah(price) + ")!");
                return;
            }

            ItemStack templateItem = getTemplateItem(pdc, itemName);
            if (templateItem == null || price <= 0) {
                MessageUtil.sendError(player, "Data toko tidak valid.");
                return;
            }

            if (ownerId.equals(player.getUniqueId())) {
                if (player.isSneaking()) {
                    int stock = countMatchingItems(chest.getInventory(), templateItem);
                    ShopMenu menu = new ShopMenu(
                            block.getLocation(),
                            player.getName(),
                            getItemDisplayName(templateItem),
                            amount,
                            shopType,
                            economyManager.formatRupiah(price),
                            stock
                    );
                    player.openInventory(menu.getInventory());
                } else {
                    updateStockLine(sign, chest.getInventory(), templateItem, amount);
                    MessageUtil.sendWarn(player, "Jongkok untuk membuka Control Panel toko.");
                }
                return;
            }

            boolean success = false;
            if (player.isSneaking() && player.hasPermission("lnsmpp.admin.shop.bypass")) {
                String ownerName = Bukkit.getOfflinePlayer(ownerId).getName();
                if (ownerName == null) {
                    ownerName = "Unknown";
                }
                int stock = countMatchingItems(chest.getInventory(), templateItem);
                AdminShopMenu adminMenu = new AdminShopMenu(
                        block.getLocation(),
                        ownerId,
                        ownerName,
                        getItemDisplayName(templateItem),
                        amount,
                        shopType,
                        economyManager.formatRupiah(price),
                        stock,
                        chest.getLocation()
                );
                player.openInventory(adminMenu.getInventory());
                return;
            }

            boolean unlimited = isUnlimitedShop(sign);
            if ("B".equals(shopType)) {
                if (player.isSneaking()) {
                    sendShopInfoChat(player, ownerId, chest, templateItem, amount, price, shopType);
                    return;
                }
                success = handleBuy(player, ownerId, chest, templateItem, amount, price, unlimited);
            } else if ("S".equals(shopType)) {
                if (player.isSneaking()) {
                    sendShopInfoChat(player, ownerId, chest, templateItem, amount, price, shopType);
                    return;
                }
                success = handleSell(player, ownerId, chest, templateItem, amount, price, unlimited);
            }

            if (success) {
                updateStockLine(sign, chest.getInventory(), templateItem, amount);
            }
        }
    }

    @EventHandler
    public void onInventoryClose(InventoryCloseEvent event) {
        if (event.getPlayer() instanceof Player player
                && event.getView() instanceof AnvilView anvil
                && pendingEdit.remove(player.getUniqueId()) != null) {
            anvil.setItem(0, null);
            anvil.setItem(1, null);
            anvil.setItem(2, null);
            return;
        }
        
        Chest targetChest = null;
        if (event.getInventory().getHolder() instanceof Chest chest) {
            targetChest = chest;
        } else if (event.getInventory().getHolder() instanceof DoubleChest doubleChest
                && doubleChest.getLeftSide() instanceof Chest left) {
            targetChest = left;
        }

        if (targetChest != null) {
            Sign shopSign = getAttachedShopSign(targetChest.getBlock());
            if (shopSign == null) {
                return;
            }

            PersistentDataContainer pdc = shopSign.getPersistentDataContainer();
            String itemName = pdc.getOrDefault(KEY_ITEM, PersistentDataType.STRING, "PENDING");
            if ("PENDING".equals(itemName)) {
                return;
            }

            ItemStack templateItem = getTemplateItem(pdc, itemName);
            int amount = pdc.getOrDefault(KEY_AMOUNT, PersistentDataType.INTEGER, 1);
            if (templateItem != null) {
                updateStockLine(shopSign, event.getInventory(), templateItem, amount);
            }
        }
    }

    @EventHandler
    public void onMenuClick(InventoryClickEvent event) {
        if (!(event.getInventory().getHolder() instanceof ShopMenu menu)) {
            return;
        }
        event.setCancelled(true);

        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }

        Block block = menu.getSignLocation().getBlock();
        if (!(block.getState() instanceof Sign sign)) {
            player.closeInventory();
            return;
        }

        PersistentDataContainer pdc = sign.getPersistentDataContainer();
        Chest chest = getAttachedChest(block);
        int amount = pdc.getOrDefault(KEY_AMOUNT, PersistentDataType.INTEGER, 1);
        long price = pdc.getOrDefault(KEY_PRICE, PersistentDataType.LONG, 0L);
        String shopType = pdc.getOrDefault(KEY_TYPE, PersistentDataType.STRING, "B");
        String itemName = pdc.getOrDefault(KEY_ITEM, PersistentDataType.STRING, "PENDING");
        ItemStack templateItem = getTemplateItem(pdc, itemName);

        int slot = event.getRawSlot();

        if (slot == ShopMenu.SLOT_PRICE) {
            player.closeInventory();
            openAnvilInput(player, sign, EditMode.PRICE, String.valueOf(price));
        } else if (slot == ShopMenu.SLOT_ITEM) {
            if (event.getClick() == ClickType.SHIFT_LEFT) {
                player.closeInventory();
                openAnvilInput(player, sign, EditMode.AMOUNT, String.valueOf(amount));
            } else {
                pdc.set(KEY_ITEM, PersistentDataType.STRING, "PENDING");
                pdc.remove(KEY_ITEM_DATA);

                SignSide front = sign.getSide(Side.FRONT);
                front.line(1, Component.text(amount + "x ???", NamedTextColor.YELLOW));
                front.line(3, Component.text("Klik dgn item", NamedTextColor.LIGHT_PURPLE));
                sign.update();

                player.closeInventory();
                MessageUtil.sendWarn(player, "Klik kanan sign toko sambil memegang item baru untuk menggantinya.");
            }
        } else if (slot == ShopMenu.SLOT_MODE) {
            String newType = "B".equals(shopType) ? "S" : "B";
            pdc.set(KEY_TYPE, PersistentDataType.STRING, newType);

            SignSide front = sign.getSide(Side.FRONT);
            String typeLabel = "B".equals(newType) ? "Beli: " : "Jual: ";
            NamedTextColor priceColor = "B".equals(newType) ? NamedTextColor.GREEN : NamedTextColor.GOLD;
            front.line(2, Component.text(typeLabel + economyManager.formatRupiah(price), priceColor));
            sign.update();

            // Refresh GUI dengan mode terbaru
            int stock = (chest != null && templateItem != null) ? countMatchingItems(chest.getInventory(), templateItem) : 0;
            String display = templateItem != null ? getItemDisplayName(templateItem) : "???";
            player.openInventory(new ShopMenu(block.getLocation(), player.getName(), display, amount, newType, economyManager.formatRupiah(price), stock).getInventory());
            MessageUtil.sendSuccess(player, "Mode toko diubah menjadi " + ("B".equals(newType) ? "Beli (B)." : "Jual (S)."));
        } else if (slot == ShopMenu.SLOT_DELETE) {
            pdc.remove(KEY_OWNER);
            pdc.remove(KEY_TYPE);
            pdc.remove(KEY_AMOUNT);
            pdc.remove(KEY_PRICE);
            pdc.remove(KEY_ITEM);
            pdc.remove(KEY_ITEM_DATA);

            // SignSide front = sign.getSide(Side.FRONT);
            // front.line(0, Component.text(""));
            // front.line(1, Component.text("Toko Dihapus", NamedTextColor.RED));
            // front.line(2, Component.text(""));
            // front.line(3, Component.text(""));
            // sign.update();
            block.setType(Material.AIR);

            player.closeInventory();
            MessageUtil.sendSuccess(player, "Toko berhasil dihapus.");
        }
    }

    @EventHandler
    public void onAdminMenuClick(InventoryClickEvent event) {
        if (!(event.getInventory().getHolder() instanceof AdminShopMenu menu)) {
            return;
        }
        event.setCancelled(true);

        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }

        if (!player.hasPermission("lnsmpp.admin.shop.bypass")) {
            player.closeInventory();
            return;
        }

        Block block = menu.getSignLocation().getBlock();
        if (!(block.getState() instanceof Sign sign)) {
            player.closeInventory();
            return;
        }

        PersistentDataContainer pdc = sign.getPersistentDataContainer();
        Chest chest = getAttachedChest(block);
        int slot = event.getRawSlot();

        if (slot == AdminShopMenu.SLOT_OPEN_CHEST) {
            player.closeInventory();
            if (chest != null) {
                player.openInventory(chest.getInventory());
            } else {
                MessageUtil.sendError(player, "Peti toko tidak ditemukan!");
            }
        } else if (slot == AdminShopMenu.SLOT_TRANSFER_OWNER) {
            UUID ownerId = getShopOwner(sign);
            String currentOwner = (ownerId != null && Bukkit.getOfflinePlayer(ownerId).getName() != null)
                    ? Bukkit.getOfflinePlayer(ownerId).getName()
                    : "NamaPemain";
            player.closeInventory();
            openAnvilInput(player, sign, EditMode.TRANSFER_OWNER, currentOwner);
        } else if (slot == AdminShopMenu.SLOT_FORCE_DELETE) {
            if (event.getClick() != ClickType.SHIFT_LEFT) {
                MessageUtil.sendWarn(player, "Gunakan Shift + Klik Kiri pada Bedrock untuk menghapus paksa toko ini!");
                return;
            }

            UUID ownerId = getShopOwner(sign);
            String ownerName = (ownerId != null && Bukkit.getOfflinePlayer(ownerId).getName() != null)
                    ? Bukkit.getOfflinePlayer(ownerId).getName()
                    : "Unknown";

            pdc.remove(KEY_OWNER);
            pdc.remove(KEY_TYPE);
            pdc.remove(KEY_AMOUNT);
            pdc.remove(KEY_PRICE);
            pdc.remove(KEY_ITEM);
            pdc.remove(KEY_ITEM_DATA);

            block.setType(Material.AIR);

            player.closeInventory();
            MessageUtil.sendSuccess(player, "Toko milik " + ownerName + " berhasil dihapus paksa.");
            Bukkit.getLogger().info("[AdminShop] " + player.getName() + " menghapus paksa toko milik " + ownerName + " di " + block.getLocation());
        }
    }

    private void openAnvilInput(Player player, Sign sign, EditMode mode, String currentValue) {
        Component title = switch (mode) {
            case PRICE -> Component.text("Masukkan Harga", NamedTextColor.DARK_GRAY);
            case AMOUNT -> Component.text("Masukkan Jumlah (1-64)", NamedTextColor.DARK_GRAY);
            case TRANSFER_OWNER -> Component.text("Username Pemilik Baru", NamedTextColor.DARK_GRAY);
        };

        ItemStack paper = new ItemStack(Material.PAPER);
        ItemMeta meta = paper.getItemMeta();
        if (meta != null) {
            meta.displayName(Component.text(currentValue));
            paper.setItemMeta(meta);
        }

        AnvilView anvil = MenuType.ANVIL.builder()
                .title(title)
                .checkReachable(false)
                .build(player);

        anvil.setItem(0, paper);

        pendingEdit.put(player.getUniqueId(), new PendingEdit(sign.getLocation(), mode));
        player.openInventory(anvil);
    }

    private boolean handleBuy(Player buyer, UUID ownerId, Chest chest, ItemStack templateItem, int amount, long price, boolean isUnlimited) {
        if (!economyManager.hasBalance(buyer.getUniqueId(), price)) {
            MessageUtil.sendError(buyer, "Saldo kamu tidak mencukupi! Dibutuhkan: " + economyManager.formatRupiah(price));
            return false;
        }

        Inventory chestInv = chest.getInventory();
        if (!isUnlimited && countMatchingItems(chestInv, templateItem) < amount) {
            MessageUtil.sendError(buyer, "Stok toko sedang habis!");
            return false;
        }

        if (!canFit(buyer.getInventory(), templateItem, amount)) {
            MessageUtil.sendError(buyer, "Inventory kamu penuh!");
            return false;
        }

        if (isUnlimited) {
            if (!economyManager.removeBalance(buyer.getUniqueId(), price)) {
                MessageUtil.sendError(buyer, "Transaksi gagal. Silakan coba lagi.");
                return false;
            }
        } else {
            if (!economyManager.transfer(buyer.getUniqueId(), ownerId, price)) {
                MessageUtil.sendError(buyer, "Transaksi gagal. Silakan coba lagi.");
                return false;
            }
            removeMatchingItems(chestInv, templateItem, amount);
        }

        giveItems(buyer.getInventory(), templateItem, amount);

        String formattedPrice = economyManager.formatRupiah(price);
        String itemLabel = amount + "x " + getItemDisplayName(templateItem);
        MessageUtil.sendSuccess(buyer, "Kamu membeli " + itemLabel + " seharga " + formattedPrice + ".");

        if (!isUnlimited) {
            Player owner = Bukkit.getPlayer(ownerId);
            if (owner != null) {
                MessageUtil.sendSuccess(owner, buyer.getName() + " membeli " + itemLabel + " dari tokomu (+" + formattedPrice + ").");
            }
        }
        return true;
    }

    private boolean handleSell(Player seller, UUID ownerId, Chest chest, ItemStack templateItem, int amount, long price, boolean isUnlimited) {
        if (!isUnlimited && !economyManager.hasBalance(ownerId, price)) {
            MessageUtil.sendError(seller, "Pemilik toko tidak memiliki cukup saldo untuk membeli item ini.");
            return false;
        }

        if (countMatchingItems(seller.getInventory(), templateItem) < amount) {
            MessageUtil.sendError(seller, "Kamu tidak memiliki cukup " + amount + "x " + getItemDisplayName(templateItem) + ".");
            return false;
        }

        Inventory chestInv = chest.getInventory();
        if (!isUnlimited && !canFit(chestInv, templateItem, amount)) {
            MessageUtil.sendError(seller, "Peti toko sedang penuh!");
            return false;
        }

        if (isUnlimited) {
            if (!economyManager.addBalance(seller.getUniqueId(), price)) {
                MessageUtil.sendError(seller, "Transaksi gagal. Silakan coba lagi.");
                return false;
            }
        } else {
            if (!economyManager.transfer(ownerId, seller.getUniqueId(), price)) {
                MessageUtil.sendError(seller, "Transaksi gagal. Silakan coba lagi.");
                return false;
            }
            giveItems(chestInv, templateItem, amount);
        }

        removeMatchingItems(seller.getInventory(), templateItem, amount);

        String formattedPrice = economyManager.formatRupiah(price);
        String itemLabel = amount + "x " + getItemDisplayName(templateItem);
        MessageUtil.sendSuccess(seller, "Kamu menjual " + itemLabel + " seharga " + formattedPrice + ".");

        if (!isUnlimited) {
            Player owner = Bukkit.getPlayer(ownerId);
            if (owner != null) {
                MessageUtil.sendSuccess(owner, seller.getName() + " menjual " + itemLabel + " ke tokomu (-" + formattedPrice + ").");
            }
        }
        return true;
    }

    public boolean createShopFromCommand(Player player, Block chestBlock, BlockFace face, int amount, long price, String shopType, ItemStack handItem, boolean isUnlimited) {
        if (!(chestBlock.getState() instanceof Chest chest)) {
            MessageUtil.sendError(player, "Target blok bukan sebuah Chest!");
            return false;
        }

        if (face != BlockFace.NORTH && face != BlockFace.SOUTH && face != BlockFace.EAST && face != BlockFace.WEST) {
            MessageUtil.sendError(player, "Pastikan menghadap sisi samping chest, bukan atasnya chest!");
            return false;
        }

        if (getAttachedShopSign(chestBlock) != null) {
            MessageUtil.sendError(player, "Chest ini sudah memiliki Sign toko!");
            return false;
        }

        Block signBlock = chestBlock.getRelative(face);
        if (!signBlock.getType().isAir()) {
            MessageUtil.sendError(player, "Ruang di depan sisi Chest tersebut terhalang blok lain!");
            return false;
        }

        signBlock.setType(Material.OAK_WALL_SIGN);
        if (signBlock.getBlockData() instanceof WallSign wallSign) {
            wallSign.setFacing(face);
            signBlock.setBlockData(wallSign);
        }

        if (!(signBlock.getState() instanceof Sign sign)) {
            return false;
        }

        boolean isPending = (handItem == null || handItem.getType().isAir());
        ItemStack templateItem = null;
        if (!isPending) {
            templateItem = handItem.clone();
            templateItem.setAmount(1);
        }

        PersistentDataContainer pdc = sign.getPersistentDataContainer();
        pdc.set(KEY_OWNER, PersistentDataType.STRING, player.getUniqueId().toString());
        pdc.set(KEY_TYPE, PersistentDataType.STRING, shopType);
        pdc.set(KEY_AMOUNT, PersistentDataType.INTEGER, amount);
        pdc.set(KEY_PRICE, PersistentDataType.LONG, price);
        if (isUnlimited) {
            pdc.set(KEY_UNLIMITED, PersistentDataType.BYTE, (byte) 1);
        }

        if (isPending) {
            pdc.set(KEY_ITEM, PersistentDataType.STRING, "PENDING");
        } else {
            pdc.set(KEY_ITEM, PersistentDataType.STRING, templateItem.getType().name());
            pdc.set(KEY_ITEM_DATA, PersistentDataType.STRING, serializeItem(templateItem));
        }

        SignSide front = sign.getSide(Side.FRONT);
        String typeLabel = "B".equals(shopType) ? "Beli: " : "Jual: ";
        NamedTextColor priceColor = "B".equals(shopType) ? NamedTextColor.GREEN : NamedTextColor.GOLD;

        front.line(0, isUnlimited
                ? Component.text("[Admin Shop]", NamedTextColor.GOLD)
                : Component.text(player.getName(), NamedTextColor.AQUA));
        front.line(2, Component.text(typeLabel + economyManager.formatRupiah(price), priceColor));

        if (isPending) {
            front.line(1, Component.text(amount + "x ???", NamedTextColor.YELLOW));
            front.line(3, Component.text("Klik dgn item", NamedTextColor.LIGHT_PURPLE));
            sign.update();
            MessageUtil.sendWarn(player, "Toko dibuat! Karena tanganmu kosong, klik kanan Sign sambil memegang item.");
        } else {
            int stock = countMatchingItems(chest.getInventory(), templateItem);
            front.line(1, Component.text(amount + "x " + getItemDisplayName(templateItem), NamedTextColor.YELLOW));
            front.line(3, isUnlimited ? formatUnlimitedStock() : formatStockComponent(stock, amount));
            sign.update();
            MessageUtil.sendSuccess(player, (isUnlimited ? "Admin Shop (Unlimited)" : "Toko")
                    + " berhasil dibuat untuk " + amount + "x " + getItemDisplayName(templateItem)
                    + " (" + typeLabel + economyManager.formatRupiah(price) + ")!");
        }

        return true;
    }

    public boolean toggleUnlimitedFromCommand(Player player, Block chestBlock) {
        Sign sign = getAttachedShopSign(chestBlock);
        if (sign == null) {
            MessageUtil.sendError(player, "Chest ini belum memiliki Sign toko!");
            return false;
        }

        PersistentDataContainer pdc = sign.getPersistentDataContainer();
        boolean newState = !isUnlimitedShop(sign);

        if (newState) {
            pdc.set(KEY_UNLIMITED, PersistentDataType.BYTE, (byte) 1);
        } else {
            pdc.remove(KEY_UNLIMITED);
        }

        SignSide front = sign.getSide(Side.FRONT);
        UUID ownerId = getShopOwner(sign);
        String ownerName = (ownerId != null && Bukkit.getOfflinePlayer(ownerId).getName() != null)
                ? Bukkit.getOfflinePlayer(ownerId).getName()
                : "Unknown";

        front.line(0, newState
                ? Component.text("[Admin Shop]", NamedTextColor.GOLD)
                : Component.text(ownerName, NamedTextColor.AQUA));

        String itemName = pdc.getOrDefault(KEY_ITEM, PersistentDataType.STRING, "PENDING");
        if (!"PENDING".equals(itemName)) {
            ItemStack templateItem = getTemplateItem(pdc, itemName);
            int amount = pdc.getOrDefault(KEY_AMOUNT, PersistentDataType.INTEGER, 1);
            if (newState) {
                front.line(3, formatUnlimitedStock());
            } else if (templateItem != null && chestBlock.getState() instanceof Chest chest) {
                int stock = countMatchingItems(chest.getInventory(), templateItem);
                front.line(3, formatStockComponent(stock, amount));
            }
        }
        sign.update();

        String status = newState ? "<green>AKTIF</green>" : "<red>NONAKTIF</red>";
        MessageUtil.sendSuccess(player, "Mode Unlimited toko sekarang " + status + ".");
        return true;
    }

    private void sendShopInfoChat(Player viewer, UUID ownerId, Chest chest, ItemStack templateItem, int amount, long price, String shopType) {
        String ownerName = Bukkit.getOfflinePlayer(ownerId).getName();
        if (ownerName == null) {
            ownerName = "Unknown";
        }

        int stock = countMatchingItems(chest.getInventory(), templateItem);
        String modeText = "B".equals(shopType) ? "Beli (dari toko)" : "Jual (ke toko)";
        NamedTextColor modeColor = "B".equals(shopType) ? NamedTextColor.GREEN : NamedTextColor.GOLD;

        Component itemHoverComponent = Component.text("[", NamedTextColor.DARK_GRAY)
                .append(Component.text(amount + "x " + getItemDisplayName(templateItem), NamedTextColor.YELLOW))
                .append(Component.text("]", NamedTextColor.DARK_GRAY))
                .hoverEvent(templateItem.asHoverEvent());

        Component message = Component.text("======== Info Toko ========", NamedTextColor.AQUA)
                .append(Component.newline())
                .append(Component.text("Pemilik: ", NamedTextColor.GRAY))
                .append(Component.text(ownerName, NamedTextColor.WHITE))
                .append(Component.newline())
                .append(Component.text("Mode: ", NamedTextColor.GRAY))
                .append(Component.text(modeText, modeColor))
                .append(Component.newline())
                .append(Component.text("Item: ", NamedTextColor.GRAY))
                .append(itemHoverComponent)
                .append(Component.newline())
                .append(Component.text("Harga: ", NamedTextColor.GRAY))
                .append(Component.text(economyManager.formatRupiah(price), NamedTextColor.GREEN))
                .append(Component.newline())
                .append(Component.text("Stok: ", NamedTextColor.GRAY))
                .append(Component.text(String.valueOf(stock), stock >= amount ? NamedTextColor.WHITE : NamedTextColor.RED))
                .append(Component.newline())
                .append(Component.text("==========================", NamedTextColor.AQUA));

        viewer.sendMessage(message);
    }

    @EventHandler
    public void onPrepareAnvil(PrepareAnvilEvent event) {
        if (!(event.getView().getPlayer() instanceof Player player)) {
            return;
        }
        if (!pendingEdit.containsKey(player.getUniqueId())) {
            return;
        }

        AnvilView anvil = event.getView();
        String renameText = anvil.getRenameText();
        if (renameText == null) {
            return;
        }

        ItemStack result = new ItemStack(Material.PAPER);
        ItemMeta meta = result.getItemMeta();
        if (meta != null) {
            meta.displayName(Component.text(renameText.trim(), NamedTextColor.GREEN));
            meta.lore(List.of(Component.text("Klik untuk menyimpan!", NamedTextColor.YELLOW)));
            result.setItemMeta(meta);
        }

        anvil.setRepairCost(0);
        event.setResult(result);
    }

    @EventHandler
    public void onAnvilClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }
        if (!(event.getView() instanceof AnvilView anvil)) {
            return;
        }
        if (!pendingEdit.containsKey(player.getUniqueId())) {
            return;
        }

        event.setCancelled(true);

        if (event.getRawSlot() != 2) {
            return;
        }

        String rawInput = anvil.getRenameText() != null ? anvil.getRenameText().trim() : "";
        PendingEdit edit = pendingEdit.remove(player.getUniqueId());

        anvil.setItem(0, null);
        anvil.setItem(1, null);
        anvil.setItem(2, null);

        player.closeInventory();

        if (!(edit.signLocation().getBlock().getState() instanceof Sign sign)) {
            return;
        }

        PersistentDataContainer pdc = sign.getPersistentDataContainer();
        SignSide front = sign.getSide(Side.FRONT);

        if (edit.mode() == EditMode.PRICE) {
            try {
                long newPrice = Long.parseLong(rawInput);
                if (newPrice <= 0) {
                    MessageUtil.sendError(player, "Harga harus lebih dari Rp0.");
                    return;
                }
                pdc.set(KEY_PRICE, PersistentDataType.LONG, newPrice);
                String shopType = pdc.getOrDefault(KEY_TYPE, PersistentDataType.STRING, "B");
                String typeLabel = "B".equals(shopType) ? "Beli: " : "Jual: ";
                NamedTextColor priceColor = "B".equals(shopType) ? NamedTextColor.GREEN : NamedTextColor.GOLD;
                front.line(2, Component.text(typeLabel + economyManager.formatRupiah(newPrice), priceColor));
                sign.update();
                MessageUtil.sendSuccess(player, "Harga toko berhasil diubah menjadi " + economyManager.formatRupiah(newPrice) + ".");
            } catch (NumberFormatException e) {
                MessageUtil.sendError(player, "Input tidak valid! Harga harus berupa angka bulat.");
            }
        } else if (edit.mode() == EditMode.AMOUNT) {
            try {
                int newAmount = Integer.parseInt(rawInput);
                if (newAmount <= 0 || newAmount > 64) {
                    MessageUtil.sendError(player, "Jumlah item harus antara 1 sampai 64.");
                    return;
                }
                pdc.set(KEY_AMOUNT, PersistentDataType.INTEGER, newAmount);
                String itemName = pdc.getOrDefault(KEY_ITEM, PersistentDataType.STRING, "PENDING");
                ItemStack templateItem = getTemplateItem(pdc, itemName);

                if (templateItem != null && !"PENDING".equals(itemName)) {
                    front.line(1, Component.text(newAmount + "x " + getItemDisplayName(templateItem), NamedTextColor.YELLOW));
                    if (isUnlimitedShop(sign)) {
                        front.line(3, formatUnlimitedStock());
                    } else {
                        Chest chest = getAttachedChest(sign.getBlock());
                        if (chest != null) {
                            int stock = countMatchingItems(chest.getInventory(), templateItem);
                            front.line(3, formatStockComponent(stock, newAmount));
                        }
                    }
                } else {
                    front.line(1, Component.text(newAmount + "x ???", NamedTextColor.YELLOW));
                }
                sign.update();
                MessageUtil.sendSuccess(player, "Jumlah item per transaksi diubah menjadi " + newAmount + "x.");
            } catch (NumberFormatException e) {
                MessageUtil.sendError(player, "Input tidak valid! Jumlah harus berupa angka bulat.");
            }
        } else if (edit.mode() == EditMode.TRANSFER_OWNER) {
            if (rawInput.isEmpty()) {
                MessageUtil.sendError(player, "Username tidak boleh kosong.");
                return;
            }
            OfflinePlayer target = Bukkit.getOfflinePlayer(rawInput);
            if (!target.hasPlayedBefore() && !target.isOnline()) {
                MessageUtil.sendError(player, "Pemain '" + rawInput + "' belum pernah masuk ke server.");
                return;
            }

            String newOwnerName = target.getName() != null ? target.getName() : rawInput;
            pdc.set(KEY_OWNER, PersistentDataType.STRING, target.getUniqueId().toString());
            front.line(0, Component.text(newOwnerName, NamedTextColor.AQUA));
            sign.update();

            MessageUtil.sendSuccess(player, "Kepemilikan toko berhasil dipindahkan ke " + newOwnerName + ".");
            Bukkit.getLogger().info("[AdminShop] " + player.getName() + " memindahkan toko di " + sign.getLocation() + " ke " + newOwnerName);
        }
    }

    @EventHandler
    public void onBlockPlace(BlockPlaceEvent event) {
        Block placed = event.getBlockPlaced();
        if (!(placed.getState() instanceof Chest)) {
            return;
        }

        Player player = event.getPlayer();
        BlockFace[] faces = {BlockFace.NORTH, BlockFace.SOUTH, BlockFace.EAST, BlockFace.WEST};

        for (BlockFace face : faces) {
            Block neighbor = placed.getRelative(face);
            if (!(neighbor.getState() instanceof Chest)) {
                continue;
            }

            Sign shopSign = getAttachedShopSign(neighbor);
            if (shopSign == null) {
                continue;
            }

            UUID ownerId = getShopOwner(shopSign);
            if (ownerId != null && !ownerId.equals(player.getUniqueId())
                    && !player.hasPermission("lnsmpp.admin.shop.bypass")) {
                event.setCancelled(true);
                MessageUtil.sendError(player, "Kamu tidak bisa menggabungkan chest ke peti toko milik orang lain!");
                return;
            }
        }
    }

    @EventHandler
    public void onBlockBreak(BlockBreakEvent event) {
        Block block = event.getBlock();
        Player player = event.getPlayer();

        if (block.getState() instanceof Sign sign) {
            UUID ownerId = getShopOwner(sign);
            if (ownerId != null && !ownerId.equals(player.getUniqueId())
                    && !player.hasPermission("lnsmpp.admin.shop.bypass")) {
                event.setCancelled(true);
                MessageUtil.sendError(player, "Kamu tidak bisa menghancurkan sign toko milik orang lain!");
            }
        } else if (block.getState() instanceof Chest) {
            Sign shopSign = getAttachedShopSign(block);
            if (shopSign != null) {
                UUID ownerId = getShopOwner(shopSign);
                if (ownerId != null && !ownerId.equals(player.getUniqueId())
                        && !player.hasPermission("lnsmpp.admin.shop.bypass")) {
                    event.setCancelled(true);
                    MessageUtil.sendError(player, "Kamu tidak bisa menghancurkan peti toko milik orang lain!");
                }
            }
        }
    }

    @EventHandler
    public void onEntityExplode(EntityExplodeEvent event) {
        event.blockList().removeIf(block -> {
            if (block.getState() instanceof Sign sign && getShopOwner(sign) != null) {
                return true;
            }
            return block.getState() instanceof Chest && getAttachedShopSign(block) != null;
        });
    }

    @EventHandler
    public void onHopperMove(InventoryMoveItemEvent event) {
        InventoryHolder sourceHolder = event.getSource().getHolder();
        if (sourceHolder instanceof Chest chest) {
            if (getAttachedShopSign(chest.getBlock()) != null) {
                event.setCancelled(true);
            }
        } else if (sourceHolder instanceof DoubleChest doubleChest
                && doubleChest.getLeftSide() instanceof Chest left) {
            if (getAttachedShopSign(left.getBlock()) != null) {
                event.setCancelled(true);
            }
        }
    }

    private boolean isUnlimitedShop(Sign sign) {
        return sign.getPersistentDataContainer().getOrDefault(KEY_UNLIMITED, PersistentDataType.BYTE, (byte) 0) == 1;
    }

    private int countMatchingItems(Inventory inv, ItemStack template) {
        int count = 0;
        for (ItemStack slot : inv.getStorageContents()) {
            if (slot != null && template.isSimilar(slot)) {
                count += slot.getAmount();
            }
        }
        return count;
    }

    private boolean canFit(Inventory inv, ItemStack template, int amount) {
        int remaining = amount;
        int maxStack = template.getMaxStackSize();

        for (ItemStack slot : inv.getStorageContents()) {
            if (slot == null || slot.getType().isAir()) {
                remaining -= maxStack;
            } else if (template.isSimilar(slot)) {
                remaining -= (maxStack - slot.getAmount());
            }

            if (remaining <= 0) {
                return true;
            }
        }
        return false;
    }

    private void removeMatchingItems(Inventory inv, ItemStack template, int amount) {
        int remaining = amount;
        ItemStack[] contents = inv.getStorageContents();

        for (int i = 0; i < contents.length && remaining > 0; i++) {
            ItemStack slot = contents[i];
            if (slot != null && template.isSimilar(slot)) {
                int take = Math.min(slot.getAmount(), remaining);
                slot.setAmount(slot.getAmount() - take);
                remaining -= take;
                if (slot.getAmount() <= 0) {
                    contents[i] = null;
                }
            }
        }
        inv.setStorageContents(contents);
    }

    private void giveItems(Inventory inv, ItemStack template, int amount) {
        int remaining = amount;
        int maxStack = template.getMaxStackSize();

        while (remaining > 0) {
            ItemStack stack = template.clone();
            int give = Math.min(remaining, maxStack);
            stack.setAmount(give);
            inv.addItem(stack);
            remaining -= give;
        }
    }

    private void updateStockLine(Sign sign, Inventory chestInv, ItemStack templateItem, int amount) {
        SignSide front = sign.getSide(Side.FRONT);
        if (isUnlimitedShop(sign)) {
            front.line(3, formatUnlimitedStock());
        } else {
            int stock = countMatchingItems(chestInv, templateItem);
            front.line(3, formatStockComponent(stock, amount));
        }
        sign.update();
    }

    private Component formatUnlimitedStock() {
        return Component.text("Stok: Unlimited", NamedTextColor.AQUA);
    }

    private Component formatStockComponent(int stock, int minAmount) {
        NamedTextColor color = stock >= minAmount ? NamedTextColor.GRAY : NamedTextColor.RED;
        return Component.text("Stok: " + stock, color);
    }

    private String getItemDisplayName(ItemStack item) {
        // Jika item adalah Enchanted Book, tampilkan nama enchantment-nya (misal: "Sharpness V")
        if (item.getType() == Material.ENCHANTED_BOOK && item.getItemMeta() instanceof EnchantmentStorageMeta meta) {
            Map<Enchantment, Integer> enchants = meta.getStoredEnchants();
            if (!enchants.isEmpty()) {
                List<String> names = new ArrayList<>();
                for (Map.Entry<Enchantment, Integer> entry : enchants.entrySet()) {
                    String enchName = formatKeyName(entry.getKey().getKey().getKey());
                    names.add(enchName + " " + toRoman(entry.getValue()));
                }
                String combined = String.join(", ", names);
                return combined.length() > 18 ? combined.substring(0, 15) + "..." : combined;
            }
        }
        return formatKeyName(item.getType().name());
    }

    private String formatKeyName(String raw) {
        String[] words = raw.toLowerCase().split("_");
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < words.length; i++) {
            if (words[i].isEmpty()) continue;
            if (i > 0) sb.append(" ");
            sb.append(Character.toUpperCase(words[i].charAt(0))).append(words[i].substring(1));
        }
        return sb.toString();
    }

    private String toRoman(int number) {
        return switch (number) {
            case 1 -> "I";
            case 2 -> "II";
            case 3 -> "III";
            case 4 -> "IV";
            case 5 -> "V";
            default -> String.valueOf(number);
        };
    }

    private String serializeItem(ItemStack item) {
        return Base64.getEncoder().encodeToString(item.serializeAsBytes());
    }

    private ItemStack deserializeItem(String base64) {
        if (base64 == null || base64.isEmpty()) return null;
        return ItemStack.deserializeBytes(Base64.getDecoder().decode(base64));
    }

    private ItemStack getTemplateItem(PersistentDataContainer pdc, String fallbackMaterialName) {
        if (pdc.has(KEY_ITEM_DATA, PersistentDataType.STRING)) {
            return deserializeItem(pdc.get(KEY_ITEM_DATA, PersistentDataType.STRING));
        }
        Material mat = Material.matchMaterial(fallbackMaterialName);
        return mat != null ? new ItemStack(mat, 1) : null;
    }

    private Chest getAttachedChest(Block signBlock) {
        if (signBlock.getBlockData() instanceof WallSign wallSign) {
            Block behind = signBlock.getRelative(wallSign.getFacing().getOppositeFace());
            if (behind.getState() instanceof Chest chest) {
                return chest;
            }
        }
        return null;
    }

    private Sign getAttachedShopSign(Block chestBlock) {
        if (!(chestBlock.getState() instanceof Chest chest)) {
            return null;
        }

        Sign direct = findShopSignOnSingleBlock(chestBlock);
        if (direct != null) {
            return direct;
        }

        InventoryHolder holder = chest.getInventory().getHolder();
        if (holder instanceof DoubleChest doubleChest) {
            if (doubleChest.getLeftSide() instanceof Chest left) {
                Sign leftSign = findShopSignOnSingleBlock(left.getBlock());
                if (leftSign != null) return leftSign;
            }
            if (doubleChest.getRightSide() instanceof Chest right) {
                Sign rightSign = findShopSignOnSingleBlock(right.getBlock());
                if (rightSign != null) return rightSign;
            }
        }

        return null;
    }

    private Sign findShopSignOnSingleBlock(Block block) {
        BlockFace[] faces = {BlockFace.NORTH, BlockFace.SOUTH, BlockFace.EAST, BlockFace.WEST};
        for (BlockFace face : faces) {
            Block relative = block.getRelative(face);
            if (relative.getBlockData() instanceof WallSign wallSign && wallSign.getFacing() == face) {
                if (relative.getState() instanceof Sign sign && getShopOwner(sign) != null) {
                    return sign;
                }
            }
        }
        return null;
    }

    private UUID getShopOwner(Sign sign) {
        String raw = sign.getPersistentDataContainer().get(KEY_OWNER, PersistentDataType.STRING);
        return raw != null ? UUID.fromString(raw) : null;
    }
}
