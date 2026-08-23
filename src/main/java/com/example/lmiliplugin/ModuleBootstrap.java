package com.example.lmiliplugin;

import fun.bm.mili.api.Mili;
import org.bukkit.Bukkit;
import org.bukkit.scheduler.BukkitTask;
import org.jetbrains.annotations.NotNull;

/**
 * Centralised task lifecycle: keeps track of timers so {@code onDisable} can
 * cancel everything deterministically.
 *
 * <p>This is a tiny, opinionated helper to make migration from Bukkit easy:
 * store every {@link BukkitTask} reference returned by
 * {@link org.bukkit.scheduler.BukkitScheduler} and cancel on disable. There is
 * no magic here — the value is the <em>convention</em>.</p>
 */
public final class ModuleBootstrap {

    private static final java.util.List<BukkitTask> TASKS = new java.util.concurrent.CopyOnWriteArrayList<>();

    private ModuleBootstrap() {}

    /**
     * Start a 1-second repeating task on the main server thread. Equivalent to
     * a Folia main-thread global region; on LMili this runs on whichever
     * scheduler the global scheduler delegates to.
     *
     * <p>If you need per-region execution, bind to an entity via
     * {@code Mili.scheduler().forEntity(entity).run(ctx -> {...})} instead.</p>
     */
    static void startRepeatingTask(@NotNull final MyLmiliPlugin plugin) {
        final BukkitTask task = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            // Cheap periodic work goes here. Keep it <1ms; offload IO to async.
            if (Mili.isSupported()) {
                // Prefer the LMili scheduler API if your plugin binds to entities.
                // For server-wide ticks, this scheduler is fine.
            }
        }, 20L, 20L); // 1s delay, 1s period
        TASKS.add(task);
    }

    static void stop(@NotNull final MyLmiliPlugin plugin) {
        int cancelled = 0;
        for (final BukkitTask t : TASKS) {
            if (!t.isCancelled()) {
                t.cancel();
                cancelled++;
            }
        }
        TASKS.clear();
        if (cancelled > 0) {
            plugin.getLogger().info("[MyLmiliPlugin] cancelled " + cancelled + " task(s)");
        }
    }
}
