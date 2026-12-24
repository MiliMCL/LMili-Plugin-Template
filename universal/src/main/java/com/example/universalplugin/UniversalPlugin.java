package com.example.universalplugin;

import com.example.universalplugin.scheduler.Cancellable;
import com.example.universalplugin.scheduler.Platform;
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

        registerCommand();
        getServer().getPluginManager().registerEvents(new UniversalListener(this), this);

        // Periodic task through the abstraction, in the global tick
        // context on every platform: main thread on Bukkit/Paper, global
        // region tick on Folia and (via the compatibility bridge) LMili.
        heartbeat = scheduler.runRepeating(
                () -> getLogger().fine("[UniversalPlugin] heartbeat on " + scheduler.platform()),
                20L, 20L * 60L);

        getLogger().info("[UniversalPlugin] enabled.");
    }

    /**
     * Command registration differs per platform: Paper ignores the
     * {@code commands:} section of paper-plugin.yml and needs Brigadier
     * lifecycle registration; Bukkit/Folia/LMili read plugin.yml and use
     * {@code getCommand}. The Paper registrar is loaded reflectively so
     * its Paper-only types never break plain Bukkit.
     */
    private void registerCommand() {
        if (scheduler.platform() == Platform.PAPER) {
            try {
                Class.forName("com.example.universalplugin.PaperCommandRegistrar")
                        .getMethod("register", UniversalPlugin.class)
                        .invoke(null, this);
                return;
            } catch (ReflectiveOperationException e) {
                getLogger().warning("[UniversalPlugin] Paper command registration failed: " + e);
                // fall through to the Bukkit path as a last resort
            }
        }
        PluginCommand command = getCommand("universal");
        if (command != null) {
            UniversalCommand executor = new UniversalCommand(this);
            command.setExecutor(executor);
            command.setTabCompleter(executor);
        } else {
            getLogger().warning("[UniversalPlugin] command 'universal' not declared in plugin.yml");
        }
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
