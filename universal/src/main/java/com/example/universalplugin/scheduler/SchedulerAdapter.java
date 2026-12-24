package com.example.universalplugin.scheduler;

import org.bukkit.Location;
import org.bukkit.entity.Entity;

/**
 * One scheduling API for Bukkit, Paper, Folia and LMili.
 *
 * <p>Rules that hold on every platform:</p>
 * <ul>
 *   <li>Never create your own threads or executors. All work goes through
 *       this adapter, which delegates to the platform scheduler
 *       (LMili unified scheduling / Folia region schedulers /
 *       BukkitScheduler).</li>
 *   <li>Touch world/entity state only inside {@link #runAt} /
 *       {@link #runForEntity} (or an event/command handler, which already
 *       runs on the owning thread). {@link #runGlobal} and the delayed /
 *       repeating / async variants are for work that does not touch the
 *       world directly.</li>
 *   <li>Delays and periods are in server ticks (20 ticks = 1 second).</li>
 * </ul>
 *
 * <p>This interface only references Bukkit types, so it loads safely on a
 * plain Bukkit server. The Folia and LMili implementations live in separate
 * classes that are only loaded after runtime detection confirms the
 * platform.</p>
 */
public interface SchedulerAdapter {

    Platform platform();

    /**
     * Run as soon as possible in the global tick context: main thread on
     * Bukkit/Paper, global region thread on Folia, and on LMili the global
     * region tick via the Bukkit compatibility bridge (not the async
     * facility). Still not a licence to touch region-owned world state:
     * use {@link #runAt} / {@link #runForEntity} for that.
     */
    void runGlobal(Runnable task);

    /** Run after {@code delayTicks} in the global tick context (see {@link #runGlobal}). */
    Cancellable runDelayed(Runnable task, long delayTicks);

    /** Run repeatedly in the global tick context (see {@link #runGlobal}). */
    Cancellable runRepeating(Runnable task, long delayTicks, long periodTicks);

    /** Run on the thread that owns {@code location} (region thread on Folia/LMili). */
    void runAt(Location location, Runnable task);

    /** Run on the thread that owns {@code entity}; dropped if it is removed first. */
    void runForEntity(Entity entity, Runnable task);

    /**
     * Run off the tick threads (async facility). This is a different
     * concept from {@link #runGlobal}: never touch world/entity state here.
     */
    Cancellable runAsync(Runnable task);

    /** Run off the tick threads after {@code delayTicks}. */
    Cancellable runAsyncDelayed(Runnable task, long delayTicks);
}
