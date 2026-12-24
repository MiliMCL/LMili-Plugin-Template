package com.example.universalplugin;

import com.example.universalplugin.scheduler.Cancellable;
import com.example.universalplugin.scheduler.PlatformDetector;
import com.example.universalplugin.scheduler.SchedulerAdapter;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * Universal plugin template entry point: one jar for Bukkit, Paper, Folia
 * and LMili.
 *
 * <p>All scheduling goes through {@link SchedulerAdapter}; never create
 * your own threads or executors (LMili requires code-level unified
 * scheduling, and Folia's region model forbids stray threads touching
 * world state).</p>
 */
public final class UniversalPlugin extends JavaPlugin {

    private SchedulerAdapter scheduler;
    private Cancellable heartbeat;

    @Override
    public void onEnable() {
        scheduler = PlatformDetector.createAdapter(this);
        getLogger().info("[UniversalPlugin] platform=" + scheduler.platform());

        PluginCommand command = getCommand("universal");
        if (command != null) {
            UniversalCommand executor = new UniversalCommand(this);
            command.setExecutor(executor);
            command.setTabCompleter(executor);
        } else {
            getLogger().warning("[UniversalPlugin] command 'universal' not declared");
        }
        getServer().getPluginManager().registerEvents(new UniversalListener(this), this);

        // Periodic task through the abstraction: main thread on
        // Bukkit/Paper, global region on Folia, unified scheduler on LMili.
        heartbeat = scheduler.runRepeating(
                () -> getLogger().fine("[UniversalPlugin] heartbeat on " + scheduler.platform()),
                20L, 20L * 60L);

        getLogger().info("[UniversalPlugin] enabled.");
    }

    @Override
    public void onDisable() {
        if (heartbeat != null) {
            heartbeat.cancel();
            heartbeat = null;
        }
        getLogger().info("[UniversalPlugin] disabled.");
    }

    public SchedulerAdapter scheduler() {
        return scheduler;
    }
}
