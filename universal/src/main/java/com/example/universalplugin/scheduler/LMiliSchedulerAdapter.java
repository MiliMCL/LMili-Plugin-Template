package com.example.universalplugin.scheduler;

import fun.bm.mili.api.CancellableTask;
import fun.bm.mili.api.EntityOrphanedException;
import fun.bm.mili.api.Mili;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.plugin.Plugin;

import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

/**
 * LMili implementation on the unified scheduler ({@code Mili.scheduler()}).
 * LMili plugins must never create their own threads; every task here goes
 * through the unified scheduler. It is initialised before plugins are
 * loaded, so this adapter is usable from {@code onEnable} of STARTUP and
 * POSTWORLD plugins alike.
 *
 * <p>Only loaded after {@link PlatformDetector} confirms LMili, so the
 * {@code fun.bm.mili.api} types never break other servers.</p>
 */
public final class LMiliSchedulerAdapter implements SchedulerAdapter {

    @SuppressWarnings("unused")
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
        // LMili has no single global tick thread; global work runs on the
        // unified scheduler, off the region tick threads. Use runAt /
        // runForEntity when the task touches world state.
        Mili.scheduler().runAsync(task);
    }

    @Override
    public Cancellable runDelayed(Runnable task, long delayTicks) {
        return wrap(Mili.scheduler().runDelayedCancellable(
                task, Math.max(0L, delayTicks) * 50L, TimeUnit.MILLISECONDS));
    }

    @Override
    public Cancellable runRepeating(Runnable task, long delayTicks, long periodTicks) {
        // The unified scheduler has no repeating primitive: self-reschedule
        // a delayed task, cancelled via the handle plus a stop flag.
        AtomicBoolean running = new AtomicBoolean(true);
        AtomicReference<CancellableTask> pending = new AtomicReference<>();
        Runnable[] step = new Runnable[1];
        step[0] = () -> {
            if (!running.get()) {
                return;
            }
            task.run();
            if (running.get()) {
                pending.set(Mili.scheduler().runDelayedCancellable(
                        step[0], Math.max(1L, periodTicks) * 50L, TimeUnit.MILLISECONDS));
            }
        };
        pending.set(Mili.scheduler().runDelayedCancellable(
                step[0], Math.max(0L, delayTicks) * 50L, TimeUnit.MILLISECONDS));
        return new Cancellable() {
            @Override
            public void cancel() {
                running.set(false);
                CancellableTask task = pending.getAndSet(null);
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

    @Override
    public void runAt(Location location, Runnable task) {
        Mili.scheduler().runAt(location, ctx -> task.run());
    }

    @Override
    public void runForEntity(Entity entity, Runnable task) {
        Mili.scheduler().forEntity(entity).run(ctx -> {
            try {
                ctx.getEntity();
            } catch (EntityOrphanedException ignored) {
                return; // entity removed before the task fired
            }
            task.run();
        });
    }

    @Override
    public Cancellable runAsync(Runnable task) {
        return wrap(Mili.scheduler().runAsyncCancellable(task));
    }

    @Override
    public Cancellable runAsyncDelayed(Runnable task, long delayTicks) {
        return runDelayed(task, delayTicks);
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
}
