package com.example.lmiliplugin;

import fun.bm.mili.api.Mili;
import fun.bm.mili.api.EntityOrphanedException;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.jetbrains.annotations.NotNull;

/**
 * Example listener demonstrating the LMili scheduler integration.
 *
 * <p>For most plain Bukkit/Paper events you don't need to switch to
 * {@code Mili.scheduler()} — the event handler already runs on the correct
 * region thread. The sample below shows how to use the LMili scheduler for an
 * <em>explicit cross-region</em> operation triggered from an event.</p>
 */
public final class MyListener implements Listener {

    private final MyLmiliPlugin plugin;

    public MyListener(@NotNull final MyLmiliPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerJoin(@NotNull final PlayerJoinEvent event) {
        final Player player = event.getPlayer();

        // Native Bukkit path — runs on the player's region thread.
        plugin.getLogger().info("[MyLmiliPlugin] " + player.getName() + " joined.");

        // LMili suspend-style path — schedule a delayed greeting on the player's entity.
        // Equivalent to Bukkit's getServer().getScheduler().runTaskLater(...), but bound
        // to the entity so it auto-cancels if the player disconnects.
        //
        // The outer call (forEntity/runDelayed) is void and does not throw; the
        // EntityOrphanedException is raised inside the consumer's ctx.getEntity()
        // call once the delayed task actually fires.
        if (Mili.isSupported()) {
            Mili.scheduler().forEntity(player).runDelayed(ctx -> {
                try {
                    final Player p = (Player) ctx.getEntity();
                    p.sendMessage("§a[LMili] Welcome! You're seeing the suspend-style scheduler.");
                } catch (EntityOrphanedException ignored) {
                    // Player disconnected before the delayed task fired — safe to ignore.
                }
            }, 20L); // 20 ticks = 1 second
        }
    }
}
