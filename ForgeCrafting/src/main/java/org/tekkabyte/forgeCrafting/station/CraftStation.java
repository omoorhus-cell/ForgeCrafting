package org.tekkabyte.forgeCrafting.station;

import org.bukkit.Location;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;

public class CraftStation {
    private final String id;
    private Location blockLocation;
    private ItemStack output;
    private final List<Requirement> requirements = new ArrayList<>();

    private final List<java.util.UUID> spawnedEntityIds = new ArrayList<>();

    public CraftStation(String id) {
        this.id = id;
    }

    public String getId() { return id; }

    public Location getBlockLocation() { return blockLocation; }
    public void setBlockLocation(Location blockLocation) { this.blockLocation = blockLocation; }

    public ItemStack getOutput() { return output; }
    public void setOutput(ItemStack output) { this.output = output; }

    public List<Requirement> getRequirements() { return requirements; }

    public List<java.util.UUID> getSpawnedEntityIds() { return spawnedEntityIds; }
}
