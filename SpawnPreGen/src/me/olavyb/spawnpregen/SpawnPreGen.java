package me.olavyb.spawnpregen;

import org.bukkit.World;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

// SpawnPreGen - pre generates chunks around spawn
// so the server doesnt lag when players first explore
// by olavyb 2012

public class SpawnPreGen extends JavaPlugin {

    // task id so we can cancel it
    private int taskid = -1;
    private boolean running = false;
    private int done = 0;
    private int total = 0;

    // current position in the loop
    private int cx, cz;
    private int startZ, endX, endZ;
    private World genWorld;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        getLogger().info("SpawnPreGen enabled. use /pregen start to begin.");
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

        if (args.length == 0) {
            sender.sendMessage(ChatColor.RED + "usage: /pregen start [radius] | stop | status");
            return true;
        }

        if (args[0].equalsIgnoreCase("stop")) {
            if (!running) {
                sender.sendMessage("pregen isnt running");
                return true;
            }
            running = false;
            if (taskid != -1) {
                getServer().getScheduler().cancelTask(taskid);
                taskid = -1;
            }
            sender.sendMessage(ChatColor.YELLOW + "stopped. completed " + done + " of " + total + " chunks");
            return true;
        }

        if (args[0].equalsIgnoreCase("status")) {
            if (!running) {
                sender.sendMessage(ChatColor.YELLOW + "not running");
            } else {
                int pct = (total > 0) ? (done * 100 / total) : 0;
                sender.sendMessage(ChatColor.GREEN + "progress: " + done + "/" + total + " (" + pct + "%)");
            }
            return true;
        }

        if (args[0].equalsIgnoreCase("start")) {
            if (running) {
                sender.sendMessage(ChatColor.RED + "already running. do /pregen stop first");
                return true;
            }

            int radius = getConfig().getInt("radius", 15);
            if (args.length >= 2) {
                try {
                    radius = Integer.parseInt(args[1]);
                } catch (NumberFormatException ex) {
                    sender.sendMessage(ChatColor.RED + "invalid radius");
                    return true;
                }
            }

            String worldname = getConfig().getString("world", "world");
            genWorld = getServer().getWorld(worldname);
            if (genWorld == null) {
                sender.sendMessage(ChatColor.RED + "world not found: " + worldname);
                return true;
            }

            // >> 4 is same as / 16, converts block coords to chunk coords
            // Sigurd told me this trick
            int spawnCX = genWorld.getSpawnLocation().getBlockX() >> 4;
            int spawnCZ = genWorld.getSpawnLocation().getBlockZ() >> 4;

            cx = spawnCX - radius;
            cz = startZ = spawnCZ - radius;
            endX = spawnCX + radius;
            endZ = spawnCZ + radius;
            done = 0;
            total = (radius * 2 + 1) * (radius * 2 + 1);
            running = true;

            final int pertick = getConfig().getInt("chunks-per-tick", 2);

            sender.sendMessage(ChatColor.GREEN + "[SpawnPreGen] starting! radius=" + radius + " total=" + total + " chunks");

            taskid = getServer().getScheduler().scheduleSyncRepeatingTask(this, new Runnable() {
                public void run() {
                    if (!running) return;

                    for (int i = 0; i < pertick; i++) {
                        if (cx > endX) {
                            // finished
                            running = false;
                            getLogger().info("SpawnPreGen done! generated " + done + " chunks");
                            if (sender instanceof Player && ((Player) sender).isOnline()) {
                                sender.sendMessage(ChatColor.GREEN + "[SpawnPreGen] done! " + done + " chunks generated.");
                            }
                            getServer().getScheduler().cancelTask(taskid);
                            taskid = -1;
                            return;
                        }

                        // true = generate chunk if it doesnt exist yet
                        genWorld.loadChunk(cx, cz, true);
                        // unload after so we dont fill RAM
                        // idk if false or true for save param, true to be safe
                        genWorld.unloadChunk(cx, cz, true);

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

        sender.sendMessage(ChatColor.RED + "unknown args");
        return true;
    }
}
