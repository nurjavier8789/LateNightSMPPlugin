package id.my.nurjavier1660.LNSMPPlugin.commands;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

import org.bukkit.FluidCollisionMode;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.block.Chest;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.RayTraceResult;
import org.jetbrains.annotations.NotNull;

import id.my.nurjavier1660.LNSMPPlugin.listeners.ShopListener;
import id.my.nurjavier1660.LNSMPPlugin.utils.MessageUtil;
import io.papermc.paper.command.brigadier.BasicCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;

public class ShopCommand implements BasicCommand {
    private static final String PERM_ADMIN = "lnsmpp.admin.shop.bypass";
    private final ShopListener shopListener;

    public ShopCommand(ShopListener shopListener) {
        this.shopListener = shopListener;
    }

    @Override
    public void execute(@NotNull CommandSourceStack stack, @NotNull String[] args) {
        CommandSender sender = stack.getSender();

        if (!(sender instanceof Player player)) {
            MessageUtil.sendWarn(sender, "Perintah ini hanya bisa digunakan oleh pemain.");
            return;
        }

        if (args.length == 0) {
            sendUsage(player);
            return;
        }

        if (args[0].equalsIgnoreCase("unlimited")) {
            if (!player.hasPermission(PERM_ADMIN)) {
                MessageUtil.sendError(player, "Kamu tidak memiliki izin untuk mengubah mode unlimited toko.");
                return;
            }

            RayTraceResult ray = player.rayTraceBlocks(5.0, FluidCollisionMode.NEVER);
            if (ray == null || ray.getHitBlock() == null) {
                MessageUtil.sendError(player, "Arahkan kursor ke sebuah Chest toko (maksimal 5 blok)!");
                return;
            }

            Block targetBlock = ray.getHitBlock();
            if (!(targetBlock.getState() instanceof Chest)) {
                MessageUtil.sendError(player, "Blok yang kamu lihat bukan sebuah Chest!");
                return;
            }

            shopListener.toggleUnlimitedFromCommand(player, targetBlock);
            return;
        }

        // Sub-command: /shop create <jumlah> <harga> [B|S] [--unlimited]
        if (args.length < 3 || !args[0].equalsIgnoreCase("create")) {
            sendUsage(player);
            return;
        }

        int amount;
        try {
            amount = Integer.parseInt(args[1]);
            if (amount <= 0 || amount > 64) {
                MessageUtil.sendError(player, "Jumlah item harus antara 1 sampai 64.");
                return;
            }
        } catch (NumberFormatException e) {
            MessageUtil.sendError(player, "Jumlah item harus berupa angka bulat.");
            return;
        }

        long price;
        try {
            price = Long.parseLong(args[2]);
            if (price <= 0) {
                MessageUtil.sendError(player, "Harga harus lebih dari Rp 0.");
                return;
            }
        } catch (NumberFormatException e) {
            MessageUtil.sendError(player, "Harga harus berupa angka bulat.");
            return;
        }

        String shopType = "B";
        boolean isUnlimited = false;

        for (int i = 3; i < args.length; i++) {
            String arg = args[i];
            if (arg.equalsIgnoreCase("--unlimited")) {
                if (!player.hasPermission(PERM_ADMIN)) {
                    MessageUtil.sendError(player, "Kamu tidak memiliki izin untuk membuat toko unlimited.");
                    return;
                }
                isUnlimited = true;
            } else if (arg.equalsIgnoreCase("B") || arg.equalsIgnoreCase("S")) {
                shopType = arg.toUpperCase();
            } else {
                MessageUtil.sendError(player, "Argumen tidak valid: '" + arg + "'. Gunakan 'B', 'S', atau '--unlimited'.");
                return;
            }
        }

        RayTraceResult ray = player.rayTraceBlocks(5.0, FluidCollisionMode.NEVER);
        if (ray == null || ray.getHitBlock() == null) {
            MessageUtil.sendError(player, "Arahkan kursor ke sebuah Chest (maksimal 5 blok)!");
            return;
        }

        Block targetBlock = ray.getHitBlock();
        BlockFace hitFace = ray.getHitBlockFace();

        if (!(targetBlock.getState() instanceof Chest) || hitFace == null) {
            MessageUtil.sendError(player, "Blok yang kamu lihat bukan sebuah Chest!");
            return;
        }

        ItemStack handItem = player.getInventory().getItemInMainHand();
        shopListener.createShopFromCommand(player, targetBlock, hitFace, amount, price, shopType, handItem, isUnlimited);
    }

    private void sendUsage(Player player) {
        if (player.hasPermission(PERM_ADMIN)) {
            MessageUtil.sendWarn(player, "Gunakan: /shop create <jumlah> <harga> [B|S] [--unlimited] atau /shop unlimited");
        } else {
            MessageUtil.sendWarn(player, "Gunakan: /shop create <jumlah> <harga> [B|S]");
        }
    }

    @Override
    public @NotNull Collection<String> suggest(@NotNull CommandSourceStack stack, @NotNull String[] args) {
        boolean isAdmin = stack.getSender().hasPermission(PERM_ADMIN);

        if (args.length <= 1) {
            String current = args.length == 1 ? args[0].toLowerCase() : "";
            List<String> subs = new ArrayList<>(List.of("create"));
            if (isAdmin) subs.add("unlimited");
            return subs.stream().filter(s -> s.startsWith(current)).toList();
        }

        if (args[0].equalsIgnoreCase("create")) {
            if (args.length == 2) {
                return List.of("1", "16", "32", "64").stream()
                        .filter(s -> s.startsWith(args[1]))
                        .toList();
            }
            if (args.length == 3) {
                return List.of("1000", "5000", "10000", "50000").stream()
                        .filter(s -> s.startsWith(args[2]))
                        .toList();
            }
            if (args.length == 4) {
                List<String> opts = new ArrayList<>(List.of("B", "S"));
                if (isAdmin) opts.add("--unlimited");
                return opts.stream()
                        .filter(s -> s.toLowerCase().startsWith(args[3].toLowerCase()))
                        .toList();
            }
            if (args.length == 5 && isAdmin && !args[3].equalsIgnoreCase("--unlimited")) {
                return List.of("--unlimited").stream()
                        .filter(s -> s.toLowerCase().startsWith(args[4].toLowerCase()))
                        .toList();
            }
        }

        return List.of();
    }
}
