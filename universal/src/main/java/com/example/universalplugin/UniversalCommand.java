package com.example.universalplugin;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.List;

/**
 * Example command. Command handlers already run on the thread that owns
 * the sender, so replying directly is safe on every platform. Anything
 * delayed or cross-region goes through the scheduler adapter.
 */
public final class UniversalCommand implements CommandExecutor, TabCompleter {

    private final UniversalPlugin plugin;

    public UniversalCommand(UniversalPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        handle(sender);
        return true;
    }

    /** Shared by the Bukkit command path and Paper's Brigadier registration. */
    public void handle(CommandSender sender) {
        sender.sendMessage("§a[UniversalPlugin] §7platform: §f" + plugin.scheduler().platform());
        if (sender instanceof Player player) {
            // Delayed greeting bound to the player entity: region thread on
            // Folia/LMili, main thread on Bukkit/Paper, dropped on logout
            // where the platform supports entity affinity.
            plugin.scheduler().runDelayed(
                    () -> plugin.scheduler().runForEntity(player,
                            () -> player.sendMessage("§7(scheduled via SchedulerAdapter)")),
                    20L);
        }
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        return List.of();
    }
}
