package org.tekkabyte.forgeCrafting.listener;

import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.plugin.Plugin;
import org.tekkabyte.forgeCrafting.station.CraftStation;
import org.tekkabyte.forgeCrafting.station.StationManager;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class RequirementColorListener implements Listener {

    private final Plugin plugin;
    private final StationManager stations;

    private final Map<UUID, Long> lastUpdate = new HashMap<>();
    private static final long COOLDOWN_MS = 250;

    public RequirementColorListener(Plugin plugin, StationManager stations) {
        this.plugin = plugin;
        this.stations = stations;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onJoin(PlayerJoinEvent e) {
        plugin.getServer().getScheduler().runTaskLater(plugin, () -> refreshNear(e.getPlayer()), 20L);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onMove(PlayerMoveEvent e) {
        if (e.getTo() == null) return;

        if (e.getFrom().getBlockX() == e.getTo().getBlockX()
                && e.getFrom().getBlockY() == e.getTo().getBlockY()
                && e.getFrom().getBlockZ() == e.getTo().getBlockZ()) return;

        Player p = e.getPlayer();

        long now = System.currentTimeMillis();
        long last = lastUpdate.getOrDefault(p.getUniqueId(), 0L);
        if (now - last < COOLDOWN_MS) return;
        lastUpdate.put(p.getUniqueId(), now);

        refreshNear(p);
    }

    private void refreshNear(Player p) {
        Location pl = p.getLocation();
        for (CraftStation st : stations.all()) {
            if (st.getBlockLocation() == null) continue;
            if (st.getBlockLocation().getWorld() == null) continue;
            if (!st.getBlockLocation().getWorld().equals(pl.getWorld())) continue;

            if (st.getBlockLocation().distanceSquared(pl) <= 64.0) {
                StationInteractListener.updateRequirementsForPlayer(p, st);
            }
        }
    }
}