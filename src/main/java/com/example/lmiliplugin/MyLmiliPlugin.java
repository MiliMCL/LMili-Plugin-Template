package com.example.lmiliplugin;

import fun.bm.mili.api.Mili;
import fun.bm.mili.api.MiliPlugin;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.NotNull;

/**
 * LMili plugin template — entry point.
 *
 * <p>This class mirrors the standard Bukkit {@link JavaPlugin} lifecycle
 * (onLoad / onEnable / onDisable) while integrating LMili-specific checks:</p>
 *
 * <ol>
 *   <li>{@link Mili#isSupported()} — soft check: are we running on LMili with
 *       RegionTickPool enabled? Always provide a graceful fallback.</li>
 *   <li>{@link Mili#version()} — print the scheduler version for diagnostics.</li>
 *   <li>{@link MiliPlugin#of(JavaPlugin)} — inspect the plugin's LMili metadata
 *       (does plugin.yml declare mili-supported: true?).</li>
 * </ol>
 *
 * <p>The class is intentionally minimal. Replace the package, class name, and
 * the {@code plugin.yml} / {@code lmili.json} fields to match your plugin.</p>
 */
public final class MyLmiliPlugin extends JavaPlugin {

    /** Cached logger-style field — keeps onEnable / onDisable symmetric. */
    private MiliPlugin miliPlugin;

    @Override
    public void onLoad() {
        // Called before onEnable. Use for config reading and metadata validation.
        // Hook point: if you have heavy I/O, do it here rather than blocking onEnable.
        getLogger().info("[MyLmiliPlugin] onLoad: plugin=" + getName() + " v" + getPluginMeta().getVersion());
    }

    @Override
    public void onEnable() {
        miliPlugin = MiliPlugin.of(this);

        // ---- 1. Log LMili integration status ----
        if (Mili.isSupported()) {
            getLogger().info("[MyLmiliPlugin] LMili scheduler v" + Mili.version()
                    + " detected — enabling suspend-style API");
        } else {
            getLogger().warning("[MyLmiliPlugin] LMili scheduler not available; "
                    + "falling back to standard Bukkit scheduler");
        }

        // ---- 2. Verify plugin.yml declared mili-supported ----
        // This is informational only — it does NOT affect loading.
        if (miliPlugin.isMiliSupported()) {
            getLogger().info("[MyLmiliPlugin] mili-supported: true (declared in plugin.yml)");
        } else {
            getLogger().info("[MyLmiliPlugin] mili-supported not declared; "
                    + "add 'mili-supported: true' to plugin.yml to advertise LMili awareness");
        }

        // ---- 3. Register commands and listeners ----
        registerCommand("mycommand", new MyCommand(this));
        getServer().getPluginManager().registerEvents(new MyListener(this), this);

        // ---- 4. Schedule a recurring task (LMili preferred path) ----
        // Pattern: prefer Mili.scheduler().forEntity(entity).run(ctx -> {...}).
        // If you don't have a bound entity, use Bukkit's getServer().getScheduler()
        // (works on every Bukkit/Paper/Folia/LMili flavour) OR schedule inside an
        // existing entity's region thread.
        ModuleBootstrap.startRepeatingTask(this);

        getLogger().info("[MyLmiliPlugin] enabled.");
    }

    @Override
    public void onDisable() {
        // Clean up timers, close DB pools, flush configs.
        ModuleBootstrap.stop(this);

        getLogger().info("[MyLmiliPlugin] disabled.");
        miliPlugin = null;
    }

    // ------------------------------------------------------------------
    //  Helpers
    // ------------------------------------------------------------------

    private void registerCommand(@NotNull final String name,
                                 @NotNull final org.bukkit.command.CommandExecutor executor) {
        final PluginCommand cmd = getCommand(name);
        if (cmd == null) {
            getLogger().warning("[MyLmiliPlugin] command '" + name + "' not declared in plugin.yml");
            return;
        }
        cmd.setExecutor(executor);
        cmd.setTabCompleter((sender, command, alias, args) -> java.util.Collections.emptyList());
    }

    /** Convenience accessor for the LMili helper. */
    public MiliPlugin miliPlugin() {
        return miliPlugin;
    }
}
