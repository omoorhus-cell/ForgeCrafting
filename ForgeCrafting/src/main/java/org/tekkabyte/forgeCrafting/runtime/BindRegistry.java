package org.tekkabyte.forgeCrafting.runtime;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class BindRegistry {
    private BindRegistry() {}

    private static final Map<UUID, String> binding = new HashMap<>();

    public static void startBinding(UUID player, String stationId) {
        binding.put(player, stationId);
    }

    public static void startBinding(org.bukkit.entity.Player p, String stationId) {
        startBinding(p.getUniqueId(), stationId);
    }

    public static String consumeBinding(UUID player) {
        return binding.remove(player);
    }

    public static boolean isBinding(UUID player) {
        return binding.containsKey(player);
    }
}
