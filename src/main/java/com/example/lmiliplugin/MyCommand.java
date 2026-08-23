package com.example.lmiliplugin;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.jetbrains.annotations.NotNull;

/**
 * Example command handler. Replace with your own /mycommand logic.
 *
 * <p>Note for Folia / LMili: command execution already happens on the correct
 * region thread for the sender's current location, so you usually don't need
 * to schedule manually. Use {@code Mili.scheduler().forEntity(sender)} only if
 * you need to escape to a different entity's region.</p>
 */
public final class MyCommand implements CommandExecutor {

    private final MyLmiliPlugin plugin;

    public MyCommand(@NotNull final MyLmiliPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull final CommandSender sender,
                             @NotNull final Command command,
                             @NotNull final String label,
                             @NotNull final String[] args) {
        if (args.length == 0) {
            sender.sendMessage("§a[MyLmiliPlugin] §7LMili template plugin, v"
                    + plugin.getPluginMeta().getVersion());
            sender.sendMessage("§7Use §f/mycommand info §7for diagnostics.");
            return true;
        }
        if ("info".equalsIgnoreCase(args[0])) {
            sender.sendMessage("§aPlugin: §f" + plugin.getName());
            sender.sendMessage("§aVersion: §f" + plugin.getPluginMeta().getVersion());
            sender.sendMessage("§aMili Supported: §f" + plugin.miliPlugin().isMiliSupported());
            sender.sendMessage("§aMili In Use: §f" + plugin.miliPlugin().isMiliInUse());
            sender.sendMessage("§aMili Scheduler: §f"
                    + (fun.bm.mili.api.Mili.isSupported() ? fun.bm.mili.api.Mili.version() : "no-op"));
            return true;
        }
        sender.sendMessage("§cUnknown subcommand: " + args[0]);
        return true;
    }
}
