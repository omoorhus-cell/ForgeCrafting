package org.tekkabyte.forgeCrafting;

import org.bukkit.plugin.java.JavaPlugin;
import org.tekkabyte.forgeCrafting.cmd.StationsCommand;
import org.tekkabyte.forgeCrafting.listener.RequirementColorListener;
import org.tekkabyte.forgeCrafting.listener.StationInteractListener;
import org.tekkabyte.forgeCrafting.station.StationManager;
import org.tekkabyte.forgeCrafting.util.Keys;

public class ForgeCrafting extends JavaPlugin {

    private StationManager stations;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        Keys.init(this);

        this.stations = new StationManager(this);
        stations.loadAll();
        stations.spawnAllHolograms();

        getCommand("stations").setExecutor(new StationsCommand(this, stations));
        getServer().getPluginManager().registerEvents(new StationInteractListener(this, stations), this);
        getServer().getPluginManager().registerEvents(new RequirementColorListener(this, stations), this);

        getLogger().info("CraftStations enabled.");
    }

    @Override
    public void onDisable() {
        if (stations != null) {
            stations.despawnAllHolograms();
        }
        getLogger().info("CraftStations disabled.");
    }

    public StationManager getStations() {
        return stations;
    }
}