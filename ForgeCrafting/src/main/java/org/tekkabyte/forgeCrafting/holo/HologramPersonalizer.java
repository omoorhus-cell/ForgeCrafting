package org.tekkabyte.forgeCrafting.holo;

import com.comphenix.protocol.PacketType;
import com.comphenix.protocol.ProtocolLibrary;
import com.comphenix.protocol.ProtocolManager;
import com.comphenix.protocol.events.PacketContainer;
import com.comphenix.protocol.wrappers.WrappedChatComponent;
import com.comphenix.protocol.wrappers.WrappedDataValue;
import org.bukkit.Bukkit;
import org.bukkit.entity.ArmorStand;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class HologramPersonalizer {

    private static final ProtocolManager pm = ProtocolLibrary.getProtocolManager();

    private HologramPersonalizer() {}

    public static void setStandNameFor(Player viewer, ArmorStand stand, String legacyText) {
        try {
            PacketContainer packet = pm.createPacket(PacketType.Play.Server.ENTITY_METADATA);
            packet.getIntegers().write(0, stand.getEntityId());

            List<WrappedDataValue> values = new ArrayList<>(2);

            Object nmsComponent = WrappedChatComponent.fromLegacyText(legacyText).getHandle();
            values.add(new WrappedDataValue(
                    2,
                    WatcherSerializers.OPT_CHAT_COMPONENT,
                    Optional.of(nmsComponent)
            ));

            values.add(new WrappedDataValue(
                    3,
                    WatcherSerializers.BOOL,
                    true
            ));

            packet.getDataValueCollectionModifier().write(0, values);

            pm.sendServerPacket(viewer, packet);

        } catch (Throwable t) {
            Bukkit.getLogger().warning("[ForgeCrafting] Failed to personalize hologram: " + t.getMessage());
        }
    }
}