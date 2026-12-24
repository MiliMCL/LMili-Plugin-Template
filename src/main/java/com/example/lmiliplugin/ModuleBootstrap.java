package com.example.lmiliplugin;

import fun.bm.mili.api.CancellableTask;
import fun.bm.mili.api.Mili;
import org.jetbrains.annotations.NotNull;

import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Centralised task lifecycle on the LMili unified scheduler.
 *
 * <p>LMili plugins must not create their own threads or executors: all
 * scheduling goes through {@link Mili#scheduler()} (code-level unified
 * scheduling). The scheduler is initialised before plugins are loaded, so
 * it is already usable from {@code onEnable} of STARTUP and POSTWORLD
 * plugins alike.</p>
 *
 * <p>The unified scheduler has no repeating-task primitive; a periodic
 * task is a self-rescheduling delayed task, cancelled via the returned
 * {@link CancellableTask} plus a stop flag.</p>
 */
public final class ModuleBootstrap {

    private static final AtomicBoolean RUNNING = new AtomicBoolean(false);
    private static volatile CancellableTask pending;

    private ModuleBootstrap() {}

    /** Start a 1-second repeating task on the unified scheduler. */
    static void startRepeatingTask(@NotNull final MyLmiliPlugin plugin) {
        if (!Mili.isSupported()) {
            plugin.getLogger().warning("[MyLmiliPlugin] LMili scheduler unavailable; periodic task skipped");
            return;
        }
        if (!RUNNING.compareAndSet(false, true)) {
            return;
        }
        scheduleNext(plugin);
    }

    private static void scheduleNext(@NotNull final MyLmiliPlugin plugin) {
        CancellableTask handle = Mili.scheduler().runDelayedCancellable(() -> {
            if (!RUNNING.get()) {
                return;
            }
            try {
                // Cheap periodic work goes here. This runs off the region
                // tick threads: do not touch entities/worlds directly. Hop
                // onto an entity or location via
                // Mili.scheduler().forEntity(entity) /
                // runAt(location, ctx -> ...) when you need world state.
            } catch (Throwable t) {
                // Log and keep the chain alive: an exception in one round
                // must not silently stop the periodic task.
                plugin.getLogger().warning(
                        "[MyLmiliPlugin] periodic task failed: " + t);
            } finally {
                if (RUNNING.get()) {
                    scheduleNext(plugin);
                }
            }
        }, 1L, TimeUnit.SECONDS);
        pending = handle;
        if (handle.isCancelled()) {
            // Submission was rejected (already-cancelled handle, no
            // exception): do not leave RUNNING=true with nothing scheduled.
            RUNNING.set(false);
            pending = null;
            plugin.getLogger().warning(
                    "[MyLmiliPlugin] periodic task submission rejected; stopped");
        }
    }

    static void stop(@NotNull final MyLmiliPlugin plugin) {
        RUNNING.set(false);
        final CancellableTask task = pending;
        pending = null;
        if (task != null) {
            task.cancel();
        }
        plugin.getLogger().info("[MyLmiliPlugin] periodic task stopped");
    }
}
