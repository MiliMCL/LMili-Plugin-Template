package com.example.universalplugin.scheduler;

import io.papermc.paper.threadedregions.scheduler.ScheduledTask;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Entity;
import org.bukkit.plugin.Plugin;

import java.util.concurrent.TimeUnit;

/**
 * Folia implementation: GlobalRegionScheduler for global work,
 * RegionScheduler / EntityScheduler for world state, AsyncScheduler for
 * off-tick work.
 *
 * <p>Only loaded after {@link PlatformDetector} confirms Folia, so the
 * Paper/Folia types referenced here never break a plain Bukkit server.</p>
 */
public final class FoliaSchedulerAdapter implements SchedulerAdapter {

    private final Plugin plugin;

    public FoliaSchedulerAdapter(Plugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public Platform platform() {
        return Platform.FOLIA;
    }

    @Override
    public void runGlobal(Runnable task) {
        Bukkit.getGlobalRegionScheduler().execute(plugin, task);
    }

    @Override
    public Cancellable runDelayed(Runnable task, long delayTicks) {
        return wrap(Bukkit.getGlobalRegionScheduler().runDelayed(
                plugin, scheduled -> task.run(), Math.max(1L, delayTicks)));
    }

    @Override
    public Cancellable runRepeating(Runnable task, long delayTicks, long periodTicks) {
        return wrap(Bukkit.getGlobalRegionScheduler().runAtFixedRate(
                plugin, scheduled -> task.run(),
                Math.max(1L, delayTicks), Math.max(1L, periodTicks)));
    }

    @Override
    public void runAt(Location location, Runnable task) {
        Bukkit.getRegionScheduler().execute(plugin, location, task);
    }

    @Override
    public void runForEntity(Entity entity, Runnable task) {
        entity.getScheduler().run(plugin, scheduled -> task.run(), null);
    }

    @Override
    public Cancellable runAsync(Runnable task) {
        return wrap(Bukkit.getAsyncScheduler().runNow(plugin, scheduled -> task.run()));
    }

    @Override
    public Cancellable runAsyncDelayed(Runnable task, long delayTicks) {
        return wrap(Bukkit.getAsyncScheduler().runDelayed(
                plugin, scheduled -> task.run(),
                Math.max(1L, delayTicks) * 50L, TimeUnit.MILLISECONDS));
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
