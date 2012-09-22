package me.olavyb.spawnpregen;

import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.plugin.java.JavaPlugin;

// SpawnPreGen - generates chunks around spawn
// use /pregen start to run it
// by olavyb

public class SpawnPreGen extends JavaPlugin {

    private int taskid = -1;
    private boolean running = false;
    private int done = 0;
    private int total = 0;

    private int cx, cz;
    private int startZ, endX, endZ;
    private World genWorld;

    @Override
    public void onEnable() {
        getLogger().info("SpawnPreGen enabled. /pregen start to begin");
    }

    @Override
    public void onDisable() {
        if (taskid != -1) {
            getServer().getScheduler().cancelTask(taskid);
        }
        getLogger().info("SpawnPreGen disabled");
    }

    @Override
    public boolean onCommand(final CommandSender sender, Command cmd, String label, String[] args) {
        if (!cmd.getName().equalsIgnoreCase("pregen")) return false;

        if (args.length == 0 || !args[0].equalsIgnoreCase("start")) {
            sender.sendMessage("usage: /pregen start [radius]");
            return true;
        }

        if (running) {
            sender.sendMessage("already running");
            return true;
        }

        int radius = 10;
        if (args.length >= 2) {
            try {
                radius = Integer.parseInt(args[1]);
            } catch (NumberFormatException ex) {
                sender.sendMessage("invalid number");
                return true;
            }
        }

        genWorld = getServer().getWorlds().get(0); // default world

        // >> 4 converts block coords to chunk coords (= divide by 16)
        // Sigurd told me this, idk what it does exactly but it works
        int spawnCX = genWorld.getSpawnLocation().getBlockX() >> 4;
        int spawnCZ = genWorld.getSpawnLocation().getBlockZ() >> 4;

        cx = spawnCX - radius;
        cz = startZ = spawnCZ - radius;
        endX = spawnCX + radius;
        endZ = spawnCZ + radius;
        done = 0;
        total = (radius * 2 + 1) * (radius * 2 + 1);
        running = true;

        sender.sendMessage("[SpawnPreGen] starting! " + total + " chunks to generate...");

        taskid = getServer().getScheduler().scheduleSyncRepeatingTask(this, new Runnable() {
            public void run() {
                if (!running) return;

                // do 2 chunks per tick so the server doesnt freeze completely
                for (int i = 0; i < 2; i++) {
                    if (cx > endX) {
                        running = false;
                        sender.sendMessage("[SpawnPreGen] done! " + done + " chunks.");
                        return;
                    }

                    genWorld.loadChunk(cx, cz, true);
                    // need to unload or we will run out of memory
                    genWorld.unloadChunk(cx, cz, false);

                    done++;
                    cz++;
                    if (cz > endZ) {
                        cz = startZ;
                        cx++;
                    }
                }
            }
        }, 20L, 1L);

        return true;
    }
}
