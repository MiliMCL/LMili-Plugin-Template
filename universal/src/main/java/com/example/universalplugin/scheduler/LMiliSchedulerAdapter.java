package com.example.universalplugin.scheduler;

import fun.bm.mili.api.CancellableTask;
import fun.bm.mili.api.EntityOrphanedException;
import fun.bm.mili.api.Mili;
import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.plugin.Plugin;

import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.logging.Level;

/**
 * LMili implementation on the unified scheduler ({@code Mili.scheduler()}).
 * LMili plugins must never create their own threads; every task here goes
 * through the unified scheduler or LMili's Bukkit compatibility bridge. It
 * is initialised before plugins are loaded, so this adapter is usable from
 * {@code onEnable} of STARTUP and POSTWORLD plugins alike.
 *
 * <p>Thread semantics, matching the other adapters:</p>
 * <ul>
 *   <li>{@link #runGlobal} / {@link #runDelayed} / {@link #runRepeating}
 *       run in the global tick context. The unified scheduler API has no
 *       global-tick primitive ({@code runAsync} is the async facility, a
 *       different concept), so these go through LMili's Bukkit
 *       compatibility bridge: {@code Bukkit.getGlobalRegionScheduler()},
 *       the same global region tick Folia exposes.</li>
 *   <li>{@link #runAsync} / {@link #runAsyncDelayed} run on the unified
 *       scheduler's async facility, off the tick threads.</li>
 *   <li>{@link #runAt} / {@link #runForEntity} run on the owning region
 *       thread via the unified scheduler.</li>
 * </ul>
 *
 * <p>Only loaded after {@link PlatformDetector} confirms LMili, so the
 * {@code fun.bm.mili.api} types never break other servers.</p>
 */
public final class LMiliSchedulerAdapter implements SchedulerAdapter {

    private final Plugin plugin;

    public LMiliSchedulerAdapter(Plugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public Platform platform() {
        return Platform.LMILI;
    }

    @Override
    public void runGlobal(Runnable task) {
        // Global tick context via the compatibility bridge; NOT
        // Mili.scheduler().runAsync(), which is the async facility and
        // would not match Bukkit main-thread / Folia global-region
        // semantics. Region-owned world state still needs runAt /
        // runForEntity.
        Bukkit.getGlobalRegionScheduler().execute(plugin, task);
    }

    @Override
    public Cancellable runDelayed(Runnable task, long delayTicks) {
        return wrap(Bukkit.getGlobalRegionScheduler().runDelayed(
                plugin, scheduled -> task.run(), Math.max(1L, delayTicks)));
    }

    @Override
    public Cancellable runRepeating(Runnable task, long delayTicks, long periodTicks) {
        // Self-rescheduling delayed task on the global tick, so the
        // exception/rejection handling matches the native template:
        // try-finally keeps the chain alive, and a rejected submission
        // (already-cancelled handle) stops the chain instead of leaving
        // it marked running with nothing scheduled.
        AtomicBoolean running = new AtomicBoolean(true);
        AtomicReference<ScheduledTask> pending = new AtomicReference<>();
        Runnable[] step = new Runnable[1];
        step[0] = () -> {
            if (!running.get()) {
                return;
            }
            try {
                task.run();
            } catch (Throwable t) {
                plugin.getLogger().log(Level.WARNING,
                        "[UniversalPlugin] repeating task failed; chain kept alive", t);
            } finally {
                if (running.get()) {
                    scheduleNext(pending, running, step[0], periodTicks);
                }
            }
        };
        scheduleNext(pending, running, step[0], delayTicks);
        return new Cancellable() {
            @Override
            public void cancel() {
                running.set(false);
                ScheduledTask task = pending.getAndSet(null);
                if (task != null) {
                    task.cancel();
                }
            }

            @Override
            public boolean isCancelled() {
                return !running.get();
            }
        };
    }

    private void scheduleNext(AtomicReference<ScheduledTask> pending,
                              AtomicBoolean running, Runnable step, long delayTicks) {
        ScheduledTask handle = Bukkit.getGlobalRegionScheduler().runDelayed(
                plugin, scheduled -> step.run(), Math.max(1L, delayTicks));
        pending.set(handle);
        if (handle.isCancelled()) {
            running.set(false);
            pending.set(null);
            plugin.getLogger().warning(
                    "[UniversalPlugin] repeating task submission rejected; stopped");
        }
    }

    @Override
    public void runAt(Location location, Runnable task) {
        Mili.scheduler().runAt(location, ctx -> task.run());
    }

    @Override
    public void runForEntity(Entity entity, Runnable task) {
        Mili.scheduler().forEntity(entity).run(ctx -> {
            final Entity current;
            try {
                // Use the entity confirmed by the context, not the
                // captured reference, which may be stale.
                current = ctx.getEntity();
            } catch (EntityOrphanedException ignored) {
                return; // entity removed before the task fired
            }
            if (current.isValid()) {
                task.run();
            }
        });
    }

    @Override
    public Cancellable runAsync(Runnable task) {
        return wrap(Mili.scheduler().runAsyncCancellable(task));
    }

    @Override
    public Cancellable runAsyncDelayed(Runnable task, long delayTicks) {
        return wrap(Mili.scheduler().runDelayedCancellable(
                task, Math.max(0L, delayTicks) * 50L, TimeUnit.MILLISECONDS));
    }

    private static Cancellable wrap(CancellableTask task) {
        return new Cancellable() {
            @Override
            public void cancel() {
                task.cancel();
            }

            @Override
            public boolean isCancelled() {
                return task.isCancelled();
            }
        };
    }

    private static Cancellable wrap(ScheduledTask task) {
        return new Cancellable() {
            @Override
            public void cancel() {
                task.cancel();
            }

            @Override
            public boolean isCancelled() {
                return task.isCancelled();
            }
        };
    }
}
