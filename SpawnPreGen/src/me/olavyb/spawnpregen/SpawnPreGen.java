package me.olavyb.spawnpregen;

import org.bukkit.plugin.java.JavaPlugin;

// chunk pregenerator - generates chunks around spawn before players get there
// should stop that freeze when players explore new areas
// wip

public class SpawnPreGen extends JavaPlugin {

    @Override
    public void onEnable() {
        getLogger().info("SpawnPreGen enabled");
    }

    @Override
    public void onDisable() {
        getLogger().info("SpawnPreGen disabled");
    }
}
