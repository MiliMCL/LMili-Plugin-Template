package com.example.universalplugin;

import io.papermc.paper.command.brigadier.Commands;
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import org.bukkit.command.CommandSender;

/**
 * Paper command registration via the Brigadier lifecycle API.
 *
 * <p>Paper does not register commands from a {@code commands:} section in
 * {@code paper-plugin.yml} (that is Bukkit {@code plugin.yml} syntax), so
 * {@code getCommand("universal")} returns null there. On Paper the command
 * is registered here instead; Bukkit/Folia/LMili keep the
 * {@code plugin.yml} + {@code getCommand} path.</p>
 *
 * <p>This class references Paper-only types and is only loaded
 * reflectively after platform detection confirms Paper, so the same jar
 * still loads on plain Bukkit.</p>
 */
public final class PaperCommandRegistrar {

    private PaperCommandRegistrar() {
    }

    /** Called reflectively from {@link UniversalPlugin#onEnable()}. */
    public static void register(UniversalPlugin plugin) {
        UniversalCommand executor = new UniversalCommand(plugin);
        plugin.getLifecycleManager().registerEventHandler(
                LifecycleEvents.COMMANDS,
                event -> event.registrar().register(
                        Commands.literal("universal")
                                .requires(source -> source.getSender()
                                        .hasPermission("universal.use"))
                                .executes(ctx -> {
                                    CommandSender sender = ctx.getSource().getSender();
                                    executor.handle(sender);
                                    return 1;
                                })
                                .build(),
                        "Show the detected platform"));
    }
}
