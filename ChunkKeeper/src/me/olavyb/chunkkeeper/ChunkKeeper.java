package me.olavyb.chunkkeeper;

import java.util.ArrayList;
import java.util.List;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.plugin.java.JavaPlugin;

// ChunkKeeper - keeps specific chunk regions always loaded
// good for spawn, hub areas, mob grinders, auto farms
// if a chunk unloads your farm stops working, this fixes that
// by olavyb 2012

public class ChunkKeeper extends JavaPlugin {

    // each entry is {worldname, chunkX, chunkZ, radius}
    private List<String[]> zones = new ArrayList<String[]>();

    private int taskid = -1;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        loadZones();
        startTask();
        getLogger().info("ChunkKeeper enabled. " + zones.size() + " zone(s) loaded.");
    }

    @Override
    public void onDisable() {
        if (taskid != -1) {
            getServer().getScheduler().cancelTask(taskid);
            taskid = -1;
        }
        getLogger().info("ChunkKeeper disabled");
    }

    private void loadZones() {
        zones.clear();
        List<String> list = getConfig().getStringList("zones");
        if (list == null) return;

        for (String entry : list) {
            // format: worldname:chunkX:chunkZ:radius
            String[] parts = entry.split(":");
            if (parts.length != 4) {
                getLogger().warning("bad zone format, skipping: " + entry);
                getLogger().warning("should be  worldname:chunkX:chunkZ:radius");
                continue;
            }
            zones.add(parts);
        }
    }

    private void startTask() {
        int interval = getConfig().getInt("check-interval", 200);

        taskid = getServer().getScheduler().scheduleSyncRepeatingTask(this, new Runnable() {
            public void run() {
                doKeep();
            }
        }, interval, interval);
    }

    private void doKeep() {
        int reloaded = 0;

        for (String[] zone : zones) {
            World w = Bukkit.getWorld(zone[0]);
            if (w == null) continue;

            int cx, cz, radius;
            try {
                cx = Integer.parseInt(zone[1]);
                cz = Integer.parseInt(zone[2]);
                radius = Integer.parseInt(zone[3]);
            } catch (NumberFormatException e) {
                // bad data in config
                continue;
            }

            for (int x = cx - radius; x <= cx + radius; x++) {
                for (int z = cz - radius; z <= cz + radius; z++) {
                    if (!w.isChunkLoaded(x, z)) {
                        w.loadChunk(x, z);
                        reloaded++;
                    }
                }
            }
        }

        if (reloaded > 0) {
            getLogger().info("ChunkKeeper: reloaded " + reloaded + " chunk(s)");
        }
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!cmd.getName().equalsIgnoreCase("ckload")) return false;

        sender.sendMessage(ChatColor.YELLOW + "[ChunkKeeper] force reloading all zones...");
        doKeep();
        sender.sendMessage(ChatColor.GREEN + "[ChunkKeeper] done");
        return true;
    }
}
