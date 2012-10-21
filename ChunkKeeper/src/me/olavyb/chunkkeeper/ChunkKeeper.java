package me.olavyb.chunkkeeper;

import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.plugin.java.JavaPlugin;

// ChunkKeeper - keeps chunks loaded
// by olavyb

public class ChunkKeeper extends JavaPlugin {

    private int taskid = -1;

    // hardcoded for now, will add config later
    // world:chunkX:chunkZ
    private String[][] zones = {
        {"world", "0", "0"}
    };

    @Override
    public void onEnable() {
        startTask();
        getLogger().info("ChunkKeeper enabled");
    }

    @Override
    public void onDisable() {
        if (taskid != -1) {
            getServer().getScheduler().cancelTask(taskid);
        }
        getLogger().info("ChunkKeeper disabled");
    }

    private void startTask() {
        // check every 10 seconds (200 ticks)
        taskid = getServer().getScheduler().scheduleSyncRepeatingTask(this, new Runnable() {
            public void run() {
                keepChunks();
            }
        }, 200L, 200L);
    }

    private void keepChunks() {
        for (String[] zone : zones) {
            World w = Bukkit.getWorld(zone[0]);
            if (w == null) continue;
            int cx = Integer.parseInt(zone[1]);
            int cz = Integer.parseInt(zone[2]);
            if (!w.isChunkLoaded(cx, cz)) {
                w.loadChunk(cx, cz);
                getLogger().info("ChunkKeeper: reloaded " + zone[0] + " " + cx + "," + cz);
            }
        }
    }
}
