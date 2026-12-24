package com.example.universalplugin.scheduler;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitTask;

/**
 * Bukkit / Paper implementation on top of {@code BukkitScheduler}.
 * Everything synchronous runs on the single main thread, so location and
 * entity affinity are no-ops here.
 */
public final class BukkitSchedulerAdapter implements SchedulerAdapter {

    private final Plugin plugin;
    private final Platform platform;

    public BukkitSchedulerAdapter(Plugin plugin, Platform platform) {
        this.plugin = plugin;
        this.platform = platform;
    }

    @Override
    public Platform platform() {
        return platform;
    }

    @Override
    public void runGlobal(Runnable task) {
        Bukkit.getScheduler().runTask(plugin, task);
    }

    @Override
    public Cancellable runDelayed(Runnable task, long delayTicks) {
        return wrap(Bukkit.getScheduler().runTaskLater(plugin, task, Math.max(0L, delayTicks)));
    }

    @Override
    public Cancellable runRepeating(Runnable task, long delayTicks, long periodTicks) {
        return wrap(Bukkit.getScheduler().runTaskTimer(
                plugin, task, Math.max(0L, delayTicks), Math.max(1L, periodTicks)));
    }

    @Override
    public void runAt(Location location, Runnable task) {
        runGlobal(task);
    }

    @Override
    public void runForEntity(Entity entity, Runnable task) {
        runGlobal(task);
    }

    @Override
    public Cancellable runAsync(Runnable task) {
        return wrap(Bukkit.getScheduler().runTaskAsynchronously(plugin, task));
    }

    @Override
    public Cancellable runAsyncDelayed(Runnable task, long delayTicks) {
        return wrap(Bukkit.getScheduler().runTaskLaterAsynchronously(
                plugin, task, Math.max(0L, delayTicks)));
    }

    private static Cancellable wrap(BukkitTask task) {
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
