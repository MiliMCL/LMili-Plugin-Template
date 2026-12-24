package com.example.universalplugin.scheduler;

import org.bukkit.plugin.Plugin;

import java.lang.reflect.Constructor;

/**
 * Runtime platform detection. Detection order: LMili (Folia-based, check
 * first) → Folia → Paper → Bukkit.
 *
 * <p>Timing: call {@link #detect()} / {@link #createAdapter(Plugin)} from
 * {@code onEnable} (or later), never from a static initializer or plugin
 * constructor. LMili detection reads {@code Mili.isSupported()}, which is
 * only true once the unified scheduler is registered; LMili registers it
 * before plugins are loaded, so detection in {@code onEnable} (STARTUP or
 * POSTWORLD) is reliable, while detecting earlier could misclassify LMili
 * as plain Folia.</p>
 *
 * <p>Only class-name strings and reflection are used here, so this class
 * itself loads on every platform. The Folia/LMili adapter classes are
 * instantiated reflectively and are therefore only loaded when the
 * platform is actually present.</p>
 */
public final class PlatformDetector {

    private PlatformDetector() {
    }

    public static Platform detect() {
        if (isLMili()) {
            return Platform.LMILI;
        }
        if (hasClass("io.papermc.paper.threadedregions.RegionizedServer")) {
            return Platform.FOLIA;
        }
        if (hasClass("io.papermc.paper.configuration.ServerConfiguration")
                || hasClass("com.destroystokyo.paper.PaperConfig")) {
            return Platform.PAPER;
        }
        return Platform.BUKKIT;
    }

    public static SchedulerAdapter createAdapter(Plugin plugin) {
        Platform platform = detect();
        return switch (platform) {
            case LMILI -> instantiate(
                    "com.example.universalplugin.scheduler.LMiliSchedulerAdapter", plugin);
            case FOLIA -> instantiate(
                    "com.example.universalplugin.scheduler.FoliaSchedulerAdapter", plugin);
            case PAPER, BUKKIT -> new BukkitSchedulerAdapter(plugin, platform);
        };
    }

    private static boolean isLMili() {
        try {
            Class<?> mili = Class.forName("fun.bm.mili.api.Mili");
            return Boolean.TRUE.equals(mili.getMethod("isSupported").invoke(null));
        } catch (ReflectiveOperationException | LinkageError e) {
            return false;
        }
    }

    private static boolean hasClass(String name) {
        try {
            Class.forName(name, false, PlatformDetector.class.getClassLoader());
            return true;
        } catch (ClassNotFoundException | LinkageError e) {
            return false;
        }
    }

    private static SchedulerAdapter instantiate(String className, Plugin plugin) {
        try {
            Constructor<?> constructor = Class.forName(className).getConstructor(Plugin.class);
            return (SchedulerAdapter) constructor.newInstance(plugin);
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Failed to create scheduler adapter " + className, e);
        }
    }
}
