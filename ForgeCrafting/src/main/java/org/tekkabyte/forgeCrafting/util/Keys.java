package org.tekkabyte.forgeCrafting.util;

import org.bukkit.NamespacedKey;
import org.bukkit.plugin.Plugin;

public final class Keys {
    private Keys() {}

    public static NamespacedKey WAND;
    public static NamespacedKey WAND_STATION_ID;

    public static NamespacedKey HOLOGRAM;
    public static NamespacedKey STATION_ID;
    public static NamespacedKey REQ_INDEX;

    public static void init(Plugin plugin) {
        WAND = new NamespacedKey(plugin, "wand");
        WAND_STATION_ID = new NamespacedKey(plugin, "wand_station_id");

        HOLOGRAM = new NamespacedKey(plugin, "hologram");
        STATION_ID = new NamespacedKey(plugin, "station_id");
        REQ_INDEX = new NamespacedKey(plugin, "req_index");
    }
}