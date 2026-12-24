package com.example.universalplugin;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;

/**
 * Example listener. Event handlers already run on the owning thread;
 * delayed follow-up work goes through the scheduler adapter.
 */
public final class UniversalListener implements Listener {

    private final UniversalPlugin plugin;

    public UniversalListener(UniversalPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        plugin.getLogger().info("[UniversalPlugin] " + player.getName() + " joined.");
        plugin.scheduler().runDelayed(
                () -> plugin.scheduler().runForEntity(player, () -> {
                    if (player.isOnline()) {
                        player.sendMessage("§a[UniversalPlugin] Welcome! Running on "
                                + plugin.scheduler().platform() + ".");
                    }
                }),
                20L);
    }
}
