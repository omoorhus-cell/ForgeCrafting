package org.tekkabyte.forgeCrafting.listener;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;
import org.tekkabyte.forgeCrafting.holo.HologramPersonalizer;
import org.tekkabyte.forgeCrafting.station.CraftStation;
import org.tekkabyte.forgeCrafting.station.Requirement;
import org.tekkabyte.forgeCrafting.station.StationManager;
import org.tekkabyte.forgeCrafting.util.Keys;
import org.tekkabyte.forgeCrafting.util.Msg;

import java.util.*;

public class StationInteractListener implements Listener {

    private final Plugin plugin;
    private final StationManager stations;

    public StationInteractListener(Plugin plugin, StationManager stations) {
        this.plugin = plugin;
        this.stations = stations;
    }

    @EventHandler(priority = EventPriority.HIGHEST, ignoreCancelled = true)
    public void onInteract(PlayerInteractEvent e) {
        if (e.getAction() != Action.RIGHT_CLICK_BLOCK) return;

        Block clicked = e.getClickedBlock();
        if (clicked == null) return;

        Player p = e.getPlayer();

        String wandStationId = getWandStationId(p.getInventory().getItemInMainHand());
        if (wandStationId != null) {
            e.setCancelled(true);

            CraftStation st = stations.get(wandStationId);
            if (st == null) {
                Msg.send(plugin, p, "notFound", Map.of(
                        "id", wandStationId,
                        "prefix", plugin.getConfig().getString("messages.prefix", "")
                ));
                return;
            }

            st.setBlockLocation(clicked.getLocation());
            stations.saveStation(st);
            stations.respawn(st);

            Msg.send(plugin, p, "bound", Map.of(
                    "id", st.getId(),
                    "prefix", plugin.getConfig().getString("messages.prefix", "")
            ));

            Bukkit.getScheduler().runTaskLater(plugin, () -> updateRequirementsForPlayer(p, st), 1L);
            return;
        }

        CraftStation st = findStationByBlock(clicked.getLocation());
        if (st == null) return;

        e.setCancelled(true);

        updateRequirementsForPlayer(p, st);
        Bukkit.getScheduler().runTaskLater(plugin, () -> updateRequirementsForPlayer(p, st), 1L);

        attemptCraft(p, st);

        updateRequirementsForPlayer(p, st);
        Bukkit.getScheduler().runTaskLater(plugin, () -> updateRequirementsForPlayer(p, st), 1L);
    }

    public static void updateRequirementsForPlayer(Player p, CraftStation st) {
        if (p == null || st == null) return;
        if (st.getBlockLocation() == null) return;

        World world = st.getBlockLocation().getWorld();
        if (world == null) return;

        Location center = st.getBlockLocation().clone().add(0.5, 1.0 + 1.8, 0.5);
        double rx = 2.0, ry = 10.0, rz = 2.0;

        for (Entity ent : world.getNearbyEntities(center, rx, ry, rz)) {
            if (!(ent instanceof ArmorStand stand)) continue;

            var pdc = stand.getPersistentDataContainer();
            if (!pdc.has(Keys.HOLOGRAM, PersistentDataType.BYTE)) continue;

            String sid = pdc.get(Keys.STATION_ID, PersistentDataType.STRING);
            if (sid == null || !sid.equalsIgnoreCase(st.getId())) continue;

            Integer reqIndex = pdc.get(Keys.REQ_INDEX, PersistentDataType.INTEGER);
            if (reqIndex == null) continue;

            if (reqIndex < 0 || reqIndex >= st.getRequirements().size()) continue;

            Requirement r = st.getRequirements().get(reqIndex);
            int have = countMatchingStatic(p, r.getItem());
            boolean ok = have >= r.getAmount();

            String line = (ok ? "§a" : "§c") + r.getAmount() + "x " + displayNameStatic(r.getItem());
            HologramPersonalizer.setStandNameFor(p, stand, line);
        }
    }

    private String getWandStationId(ItemStack it) {
        if (it == null || it.getType() == Material.AIR) return null;
        if (!it.hasItemMeta()) return null;

        var pdc = it.getItemMeta().getPersistentDataContainer();
        if (!pdc.has(Keys.WAND, PersistentDataType.BYTE)) return null;

        String id = pdc.get(Keys.WAND_STATION_ID, PersistentDataType.STRING);
        if (id == null || id.isBlank()) return null;

        return id.toLowerCase(Locale.ROOT);
    }

    private CraftStation findStationByBlock(Location clickedBlockLoc) {
        if (clickedBlockLoc == null || clickedBlockLoc.getWorld() == null) return null;

        for (CraftStation st : stations.all()) {
            Location bl = st.getBlockLocation();
            if (bl == null || bl.getWorld() == null) continue;
            if (sameBlock(bl, clickedBlockLoc)) return st;
        }
        return null;
    }

    private boolean sameBlock(Location a, Location b) {
        World aw = a.getWorld();
        World bw = b.getWorld();
        if (aw == null || bw == null) return false;
        if (!aw.getUID().equals(bw.getUID())) return false;

        return a.getBlockX() == b.getBlockX()
                && a.getBlockY() == b.getBlockY()
                && a.getBlockZ() == b.getBlockZ();
    }

    private void attemptCraft(Player p, CraftStation st) {
        if (st.getOutput() == null) return;

        Map<Requirement, Integer> missing = new LinkedHashMap<>();
        for (Requirement r : st.getRequirements()) {
            int have = countMatching(p, r.getItem());
            if (have < r.getAmount()) missing.put(r, r.getAmount() - have);
        }

        if (!missing.isEmpty()) {
            Msg.send(plugin, p, "craftMissing", Map.of(
                    "prefix", plugin.getConfig().getString("messages.prefix", "")
            ));

            for (var entry : missing.entrySet()) {
                Requirement r = entry.getKey();
                int need = entry.getValue();

                Msg.send(plugin, p, "craftMissingLine", Map.of(
                        "amount", String.valueOf(need),
                        "item", displayName(r.getItem()),
                        "prefix", plugin.getConfig().getString("messages.prefix", "")
                ));
            }
            return;
        }

        for (Requirement r : st.getRequirements()) {
            removeMatching(p, r.getItem(), r.getAmount());
        }

        ItemStack out = st.getOutput().clone();
        Map<Integer, ItemStack> overflow = p.getInventory().addItem(out);
        for (ItemStack extra : overflow.values()) {
            p.getWorld().dropItemNaturally(p.getLocation(), extra);
        }

        Msg.send(plugin, p, "craftSuccess", Map.of(
                "item", displayName(out),
                "prefix", plugin.getConfig().getString("messages.prefix", "")
        ));
    }

    private int countMatching(Player p, ItemStack template) {
        int total = 0;
        for (ItemStack it : p.getInventory().getContents()) {
            if (it == null || it.getType() == Material.AIR) continue;
            if (isSimilarStrict(it, template)) total += it.getAmount();
        }
        return total;
    }

    private void removeMatching(Player p, ItemStack template, int amount) {
        int remaining = amount;
        ItemStack[] contents = p.getInventory().getContents();

        for (int i = 0; i < contents.length; i++) {
            ItemStack it = contents[i];
            if (it == null || it.getType() == Material.AIR) continue;
            if (!isSimilarStrict(it, template)) continue;

            int take = Math.min(remaining, it.getAmount());
            it.setAmount(it.getAmount() - take);
            remaining -= take;

            if (it.getAmount() <= 0) contents[i] = null;
            if (remaining <= 0) break;
        }

        p.getInventory().setContents(contents);
        p.updateInventory();
    }

    private boolean isSimilarStrict(ItemStack a, ItemStack b) {
        if (a.getType() != b.getType()) return false;

        boolean aMeta = a.hasItemMeta();
        boolean bMeta = b.hasItemMeta();
        if (aMeta != bMeta) return false;
        if (!aMeta) return true;

        return Objects.equals(a.getItemMeta(), b.getItemMeta());
    }

    private String displayName(ItemStack it) {
        if (it == null) return "Unknown";
        if (it.hasItemMeta() && it.getItemMeta().hasDisplayName()) {
            return it.getItemMeta().getDisplayName();
        }
        return niceMaterial(it.getType().name());
    }

    private String niceMaterial(String enumName) {
        String name = enumName.toLowerCase(Locale.ROOT).replace('_', ' ');
        String[] parts = name.split(" ");
        StringBuilder sb = new StringBuilder();
        for (String p : parts) {
            if (p.isEmpty()) continue;
            sb.append(Character.toUpperCase(p.charAt(0))).append(p.substring(1)).append(" ");
        }
        return sb.toString().trim();
    }

    private static int countMatchingStatic(Player p, ItemStack template) {
        int total = 0;
        for (ItemStack it : p.getInventory().getContents()) {
            if (it == null || it.getType() == Material.AIR) continue;
            if (isSimilarStrictStatic(it, template)) total += it.getAmount();
        }
        return total;
    }

    private static boolean isSimilarStrictStatic(ItemStack a, ItemStack b) {
        if (a.getType() != b.getType()) return false;
        if (a.hasItemMeta() != b.hasItemMeta()) return false;
        if (!a.hasItemMeta()) return true;
        return Objects.equals(a.getItemMeta(), b.getItemMeta());
    }

    private static String displayNameStatic(ItemStack it) {
        if (it == null) return "Unknown";
        if (it.hasItemMeta() && it.getItemMeta().hasDisplayName()) return it.getItemMeta().getDisplayName();
        return niceMaterialStatic(it.getType().name());
    }

    private static String niceMaterialStatic(String enumName) {
        String name = enumName.toLowerCase(Locale.ROOT).replace('_', ' ');
        String[] parts = name.split(" ");
        StringBuilder sb = new StringBuilder();
        for (String p : parts) {
            if (p.isEmpty()) continue;
            sb.append(Character.toUpperCase(p.charAt(0))).append(p.substring(1)).append(" ");
        }
        return sb.toString().trim();
    }
}