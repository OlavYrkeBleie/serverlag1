package me.olavyb.chunkkeeper;

import java.util.ArrayList;
import java.util.List;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.plugin.java.JavaPlugin;

// ChunkKeeper - keeps configured zones always loaded
// by olavyb
// fixed: task wasnt being cancelled properly on disable, leaked memory over time

public class ChunkKeeper extends JavaPlugin {

    private List<String[]> zones = new ArrayList<String[]>();
    private int taskid = -1;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        loadZones();
        keepChunks();
        startTask();
        getLogger().info("ChunkKeeper enabled. " + zones.size() + " zone(s) loaded.");
    }

    @Override
    public void onDisable() {
        if (taskid != -1) {
            getServer().getScheduler().cancelTask(taskid);
            taskid = -1;
        }
        zones.clear(); // help gc
        getLogger().info("ChunkKeeper disabled");
    }

    private void loadZones() {
        zones.clear();
        List<String> list = getConfig().getStringList("zones");
        if (list == null) return;
        for (String entry : list) {
            String[] parts = entry.split(":");
            if (parts.length != 4) {
                getLogger().warning("bad zone format, skipping: " + entry);
                getLogger().warning("expected: worldname:chunkX:chunkZ:radius");
                continue;
            }
            zones.add(parts);
        }
    }

    private void startTask() {
        int interval = getConfig().getInt("check-interval", 200);
        taskid = getServer().getScheduler().scheduleSyncRepeatingTask(this, new Runnable() {
            public void run() {
                keepChunks();
            }
        }, interval, interval);
    }

    private void keepChunks() {
        int reloaded = 0;
        for (String[] zone : zones) {
            World w = Bukkit.getWorld(zone[0]);
            if (w == null) continue;
            try {
                int cx = Integer.parseInt(zone[1]);
                int cz = Integer.parseInt(zone[2]);
                int radius = Integer.parseInt(zone[3]);
                for (int x = cx - radius; x <= cx + radius; x++) {
                    for (int z = cz - radius; z <= cz + radius; z++) {
                        if (!w.isChunkLoaded(x, z)) {
                            w.loadChunk(x, z);
                            reloaded++;
                        }
                    }
                }
            } catch (NumberFormatException e) {
                continue;
            }
        }
        if (reloaded > 0) {
            getLogger().info("ChunkKeeper: reloaded " + reloaded + " chunk(s)");
        }
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!cmd.getName().equalsIgnoreCase("ckload")) return false;
        sender.sendMessage(ChatColor.YELLOW + "[ChunkKeeper] reloading zones...");
        keepChunks();
        sender.sendMessage(ChatColor.GREEN + "[ChunkKeeper] done");
        return true;
    }
}
