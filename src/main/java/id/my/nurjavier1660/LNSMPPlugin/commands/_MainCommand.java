package id.my.nurjavier1660.LNSMPPlugin.commands;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;

import id.my.nurjavier1660.LNSMPPlugin.LNSMPPlugin;
import io.papermc.paper.command.brigadier.BasicCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;

public class _MainCommand {
    private final RestartServerCommand restartServerCommand;
    private final ReloadCommand reloadCommand;
    private final SpecialItemCommand specialItemCommand;
    private final CountdownCommand countdownCommand;
    private final MigrateCommand migrateCommand;

    public _MainCommand(LNSMPPlugin plugin) {
        this.restartServerCommand = new RestartServerCommand(plugin);
        this.reloadCommand = new ReloadCommand(plugin);
        this.specialItemCommand = new SpecialItemCommand(plugin.getSpecialItemManager());
        this.countdownCommand = new CountdownCommand(plugin.getCountdownManager());
        this.migrateCommand = new MigrateCommand(plugin, plugin.getHomeManager());
    }

    public RestartServerCommand getRestartServerCommand() {
        return restartServerCommand;
    }

    public LiteralArgumentBuilder<CommandSourceStack> buildBrigadier() {
        return Commands.literal("lnsmpp")
                .then(wrapBasicCommand("reload", reloadCommand))
                .then(wrapBasicCommand("restartserver", restartServerCommand))
                .then(wrapBasicCommand("specialitem", specialItemCommand))
                .then(wrapBasicCommand("migrate", migrateCommand))
                .then(countdownCommand.buildBrigadier());
    }

    private LiteralArgumentBuilder<CommandSourceStack> wrapBasicCommand(String name, BasicCommand cmd) {
        return Commands.literal(name)
                .requires(src -> cmd.canUse(src.getSender()))
                .executes(ctx -> {
                    cmd.execute(ctx.getSource(), new String[0]);
                    return 1;
                })
                .then(Commands.argument("args", StringArgumentType.greedyString())
                        .suggests((ctx, builder) -> {
                            String rem = builder.getRemaining();
                            String[] parts = rem.isEmpty() ? new String[]{""} : rem.split("\\s+", -1);
                            String[] lastTokenHolder = {parts[parts.length - 1]};
                            cmd.suggest(ctx.getSource(), parts).stream()
                                    .filter(s -> s.toLowerCase().startsWith(lastTokenHolder[0].toLowerCase()))
                                    .forEach(builder::suggest);
                            return builder.buildFuture();
                        })
                        .executes(ctx -> {
                            String raw = StringArgumentType.getString(ctx, "args").trim();
                            String[] args = raw.isEmpty() ? new String[0] : raw.split("\\s+");
                            cmd.execute(ctx.getSource(), args);
                            return 1;
                        }));
    }
}
