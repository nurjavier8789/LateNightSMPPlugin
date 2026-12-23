package id.my.nurjavier1660.LNSMPPlugin.commands;

import java.util.Map;
import java.util.List;
import java.util.HashMap;
import java.util.Arrays;
import java.util.Collection;

import org.bukkit.command.CommandSender;
import org.jetbrains.annotations.NotNull;

import id.my.nurjavier1660.LNSMPPlugin.LNSMPPlugin;
import io.papermc.paper.command.brigadier.BasicCommand;
import id.my.nurjavier1660.LNSMPPlugin.utils.MessageUtil;
import io.papermc.paper.command.brigadier.CommandSourceStack;

public class _MainCommand implements BasicCommand {
    private final Map<String, BasicCommand> subCommands = new HashMap<>();
    private final RestartServerCommand restartServerCommand;

    public _MainCommand(LNSMPPlugin plugin) {
        this.restartServerCommand = new RestartServerCommand(plugin);

        subCommands.put("reload", new ReloadCommand(plugin));
        subCommands.put("restartserver", restartServerCommand);
        subCommands.put("specialitem", new SpecialItemCommand(plugin.getSpecialItemManager()));
    }

    public RestartServerCommand getRestartServerCommand() {
        return restartServerCommand;
    }

    @Override
    public void execute(@NotNull CommandSourceStack stack, @NotNull String[] args) {
        CommandSender sender = stack.getSender();

        if (args.length == 0) {
            String available = String.join("|", subCommands.keySet());
            MessageUtil.sendWarn(sender, "Gunakan: /lnsmpp <" + available + ">");
            return;
        }

        // Cari sub-command berdasarkan argumen pertama
        String subName = args[0].toLowerCase();
        BasicCommand subCommand = subCommands.get(subName);

        if (subCommand != null) {
            String[] subArgs = Arrays.copyOfRange(args, 1, args.length);
            subCommand.execute(stack, subArgs);
        } else {
            MessageUtil.sendError(sender, "Sub-perintah '" + args[0] + "' tidak dikenal.");
        }
    }

    @Override
    public @NotNull Collection<String> suggest(@NotNull CommandSourceStack stack, @NotNull String[] args) {
        CommandSender sender = stack.getSender();

        if (args.length <= 1) {
            String current = args.length == 1 ? args[0].toLowerCase() : "";
            return subCommands.entrySet().stream()
                    .filter(entry -> entry.getValue().canUse(sender))
                    .map(Map.Entry::getKey)
                    .filter(name -> name.startsWith(current))
                    .toList();
        }

        String subName = args[0].toLowerCase();
        BasicCommand subCommand = subCommands.get(subName);
        if (subCommand != null && subCommand.canUse(sender)) {
            String[] subArgs = Arrays.copyOfRange(args, 1, args.length);
            return subCommand.suggest(stack, subArgs);
        }

        return List.of();
    }
}
