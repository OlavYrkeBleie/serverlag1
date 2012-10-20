package me.olavyb.chunkkeeper;

import org.bukkit.plugin.java.JavaPlugin;

// ChunkKeeper - forces certain chunks to stay loaded
// useful for spawn, mob grinders, redstone machines etc
// wip

public class ChunkKeeper extends JavaPlugin {

    @Override
    public void onEnable() {
        getLogger().info("ChunkKeeper enabled (wip)");
    }

    @Override
    public void onDisable() {
        getLogger().info("ChunkKeeper disabled");
    }
}
