package org.tekkabyte.forgeCrafting.station;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;
import org.bukkit.util.Transformation;
import org.joml.Vector3f;
import org.tekkabyte.forgeCrafting.util.ItemIO;
import org.tekkabyte.forgeCrafting.util.Keys;

import java.util.*;

public class StationManager {

    private final Plugin plugin;
    private final Map<String, CraftStation> stations = new HashMap<>();

    public StationManager(Plugin plugin) {
        this.plugin = plugin;
    }

    public Collection<CraftStation> all() {
        return stations.values();
    }

    public CraftStation get(String id) {
        if (id == null) return null;
        return stations.get(id.toLowerCase(Locale.ROOT));
    }

    public CraftStation create(String id) {
        String key = id.toLowerCase(Locale.ROOT);
        CraftStation st = new CraftStation(key);
        stations.put(key, st);
        saveStation(st);
        return st;
    }

    public boolean delete(String id) {
        CraftStation st = get(id);
        if (st == null) return false;

        despawnHologram(st);
        stations.remove(st.getId());
        plugin.getConfig().set("stations." + st.getId(), null);
        plugin.saveConfig();
        return true;
    }

    public void loadAll() {
        stations.clear();

        ConfigurationSection sec = plugin.getConfig().getConfigurationSection("stations");
        if (sec == null) return;

        for (String id : sec.getKeys(false)) {
            ConfigurationSection s = sec.getConfigurationSection(id);
            if (s == null) continue;

            CraftStation st = new CraftStation(id.toLowerCase(Locale.ROOT));

            String worldName = s.getString("world");
            World w = worldName == null ? null : Bukkit.getWorld(worldName);
            if (w != null) {
                int x = s.getInt("x");
                int y = s.getInt("y");
                int z = s.getInt("z");
                st.setBlockLocation(new Location(w, x, y, z));
            }

            String out64 = s.getString("output");
            if (out64 != null && !out64.isEmpty()) {
                st.setOutput(ItemIO.fromBase64(out64));
            }

            List<Map<?, ?>> reqs = s.getMapList("requirements");
            for (Map<?, ?> m : reqs) {
                Object item64 = m.get("item");
                Object amt = m.get("amount");
                if (item64 instanceof String str && amt instanceof Number num) {
                    ItemStack it = ItemIO.fromBase64(str);
                    st.getRequirements().add(new Requirement(it, num.intValue()));
                }
            }

            stations.put(st.getId(), st);
        }
    }

    public void saveStation(CraftStation st) {
        String path = "stations." + st.getId();

        if (st.getBlockLocation() != null) {
            plugin.getConfig().set(path + ".world", st.getBlockLocation().getWorld().getName());
            plugin.getConfig().set(path + ".x", st.getBlockLocation().getBlockX());
            plugin.getConfig().set(path + ".y", st.getBlockLocation().getBlockY());
            plugin.getConfig().set(path + ".z", st.getBlockLocation().getBlockZ());
        }

        if (st.getOutput() != null) {
            plugin.getConfig().set(path + ".output", ItemIO.toBase64(st.getOutput()));
        }

        List<Map<String, Object>> reqs = new ArrayList<>();
        for (Requirement r : st.getRequirements()) {
            reqs.add(Map.of(
                    "item", ItemIO.toBase64(r.getItem()),
                    "amount", r.getAmount()
            ));
        }
        plugin.getConfig().set(path + ".requirements", reqs);

        plugin.saveConfig();
    }

    public void spawnAllHolograms() {
        for (CraftStation st : stations.values()) spawnHologram(st);
    }

    public void despawnAllHolograms() {
        for (CraftStation st : stations.values()) despawnHologram(st);
    }

    public void respawn(CraftStation st) {
        despawnHologram(st);
        spawnHologram(st);
    }

    public void spawnHologram(CraftStation st) {
        if (st.getBlockLocation() == null || st.getOutput() == null) return;

        Location block = st.getBlockLocation();
        if (block.getWorld() == null) return;

        Location base = block.clone().add(0.5, 1.0, 0.5);

        double lineSpacing = plugin.getConfig().getDouble("hologram.line-spacing", 0.27);
        double topOffset = plugin.getConfig().getDouble("hologram.top-offset", 1.55);
        double itemOffset = plugin.getConfig().getDouble("hologram.item-offset", 1.05);
        double requirementsGap = plugin.getConfig().getDouble("hologram.requirements-gap", 0.25);

        double minAboveBlock = plugin.getConfig().getDouble("hologram.min-above-block", 0.5);

        List<SpawnEntry> entries = new ArrayList<>();

        String outName = (st.getOutput().hasItemMeta() && st.getOutput().getItemMeta().hasDisplayName())
                ? st.getOutput().getItemMeta().getDisplayName()
                : "§f" + niceMaterial(st.getOutput().getType().name());

        entries.add(SpawnEntry.text(topOffset, outName));

        String firstLore = null;
        if (st.getOutput().hasItemMeta() && st.getOutput().getItemMeta().hasLore()) {
            List<String> lore = st.getOutput().getItemMeta().getLore();
            if (lore != null && !lore.isEmpty() && lore.get(0) != null && !lore.get(0).isBlank()) {
                firstLore = lore.get(0);
            }
        }
        if (firstLore != null) {
            entries.add(SpawnEntry.text(topOffset - lineSpacing, firstLore));
        }

        entries.add(SpawnEntry.item(itemOffset, st.getOutput().clone()));

        entries.add(SpawnEntry.item(itemOffset, st.getOutput().clone()));

        double itemClearance = plugin.getConfig().getDouble("hologram.item-clearance", 0.55);

        double y = itemOffset - (itemClearance + requirementsGap);
        entries.add(SpawnEntry.text(y, "§7REQUIREMENTS"));
        y -= lineSpacing;

        for (int i = 0; i < st.getRequirements().size(); i++) {
            Requirement r = st.getRequirements().get(i);

            String neutral = "§7" + r.getAmount() + "x " + displayName(r.getItem());
            entries.add(SpawnEntry.req(y, neutral, i));
            y -= lineSpacing;
        }

        double lowestYOffset = Double.POSITIVE_INFINITY;

        for (SpawnEntry se : entries) {
            lowestYOffset = Math.min(lowestYOffset, se.yOffset);
        }

        double lowestAbsolute = base.getY() + lowestYOffset;

        double minAllowed = (block.getY() + 1.0) + minAboveBlock;

        double shift = 0.0;
        if (lowestAbsolute < minAllowed) {
            shift = (minAllowed - lowestAbsolute);
        }

        st.getSpawnedEntityIds().clear();

        for (SpawnEntry se : entries) {
            Location loc = base.clone().add(0, se.yOffset + shift, 0);

            if (se.kind == SpawnKind.ITEM) {
                UUID id = spawnItemDisplay(loc, st, se.itemStack);
                st.getSpawnedEntityIds().add(id);
                continue;
            }

            if (se.kind == SpawnKind.TEXT) {
                UUID id = spawnLine(loc, st, se.text, null);
                st.getSpawnedEntityIds().add(id);
                continue;
            }

            if (se.kind == SpawnKind.REQ) {
                UUID id = spawnLine(loc, st, se.text, se.reqIndex);
                st.getSpawnedEntityIds().add(id);
            }
        }
    }

    public void despawnHologram(CraftStation st) {
        for (UUID uuid : new ArrayList<>(st.getSpawnedEntityIds())) {
            Entity e = Bukkit.getEntity(uuid);
            if (e != null) e.remove();
        }
        st.getSpawnedEntityIds().clear();

        if (st.getBlockLocation() == null) return;
        if (st.getBlockLocation().getWorld() == null) return;

        Location base = st.getBlockLocation().clone().add(0.5, 1.0, 0.5);
        Collection<Entity> nearby = base.getWorld().getNearbyEntities(base, 1.5, 8.0, 1.5);

        for (Entity e : nearby) {
            if (!e.getPersistentDataContainer().has(Keys.HOLOGRAM, PersistentDataType.BYTE)) continue;
            String sid = e.getPersistentDataContainer().get(Keys.STATION_ID, PersistentDataType.STRING);
            if (sid != null && sid.equalsIgnoreCase(st.getId())) e.remove();
        }
    }

    private UUID spawnLine(Location loc, CraftStation st, String text, Integer reqIndex) {
        ArmorStand as = loc.getWorld().spawn(loc, ArmorStand.class, stand -> {
            stand.setVisible(false);
            stand.setMarker(true);
            stand.setGravity(false);
            stand.setSmall(true);
            stand.setCustomNameVisible(true);
            stand.setCustomName(text);
            stand.setInvulnerable(true);
            stand.setCollidable(false);

            stand.getPersistentDataContainer().set(Keys.HOLOGRAM, PersistentDataType.BYTE, (byte) 1);
            stand.getPersistentDataContainer().set(Keys.STATION_ID, PersistentDataType.STRING, st.getId());
            if (reqIndex != null) {
                stand.getPersistentDataContainer().set(Keys.REQ_INDEX, PersistentDataType.INTEGER, reqIndex);
            }
        });
        return as.getUniqueId();
    }

    private UUID spawnItemDisplay(Location loc, CraftStation st, ItemStack item) {
        ItemDisplay disp = loc.getWorld().spawn(loc, ItemDisplay.class, d -> {
            d.setItemStack(item.clone());
            d.setBillboard(Display.Billboard.CENTER);
            d.setBrightness(new Display.Brightness(15, 15));

            Transformation t = d.getTransformation();
            d.setTransformation(new Transformation(
                    t.getTranslation(),
                    t.getLeftRotation(),
                    new Vector3f(0.8f, 0.8f, 0.8f),
                    t.getRightRotation()
            ));

            d.getPersistentDataContainer().set(Keys.HOLOGRAM, PersistentDataType.BYTE, (byte) 1);
            d.getPersistentDataContainer().set(Keys.STATION_ID, PersistentDataType.STRING, st.getId());
        });
        return disp.getUniqueId();
    }

    private String displayName(ItemStack it) {
        if (it == null) return "Unknown";
        if (it.hasItemMeta() && it.getItemMeta().hasDisplayName()) return it.getItemMeta().getDisplayName();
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

    private enum SpawnKind { TEXT, ITEM, REQ }

    private static final class SpawnEntry {
        final SpawnKind kind;
        final double yOffset;
        final String text;
        final ItemStack itemStack;
        final Integer reqIndex;

        private SpawnEntry(SpawnKind kind, double yOffset, String text, ItemStack itemStack, Integer reqIndex) {
            this.kind = kind;
            this.yOffset = yOffset;
            this.text = text;
            this.itemStack = itemStack;
            this.reqIndex = reqIndex;
        }

        static SpawnEntry text(double yOffset, String text) {
            return new SpawnEntry(SpawnKind.TEXT, yOffset, text, null, null);
        }

        static SpawnEntry item(double yOffset, ItemStack itemStack) {
            return new SpawnEntry(SpawnKind.ITEM, yOffset, null, itemStack, null);
        }

        static SpawnEntry req(double yOffset, String text, int reqIndex) {
            return new SpawnEntry(SpawnKind.REQ, yOffset, text, null, reqIndex);
        }
    }
}