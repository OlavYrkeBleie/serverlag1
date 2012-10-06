package me.olavyb.spawnpregen;

import org.bukkit.World;
import org.bukkit.ChatColor;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.plugin.java.JavaPlugin;

// SpawnPreGen - generates chunks around spawn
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
        saveDefaultConfig();
        getLogger().info("SpawnPreGen enabled. /pregen start to begin");
    }

    @Override
    public void onDisable() {
        if (taskid != -1) {
            getServer().getScheduler().cancelTask(taskid);
        }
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
                sender.sendMessage("not running");
                return true;
            }
            running = false;
            if (taskid != -1) {
                getServer().getScheduler().cancelTask(taskid);
                taskid = -1;
            }
            sender.sendMessage(ChatColor.YELLOW + "stopped at " + done + "/" + total + " chunks");
            return true;
        }

        if (args[0].equalsIgnoreCase("status")) {
            if (!running) {
                sender.sendMessage("not running");
            } else {
                sender.sendMessage("progress: " + done + "/" + total + " chunks");
            }
            return true;
        }

        if (args[0].equalsIgnoreCase("start")) {
            if (running) {
                sender.sendMessage(ChatColor.RED + "already running. /pregen stop first");
                return true;
            }

            int radius = getConfig().getInt("radius", 15);
            if (args.length >= 2) {
                try {
                    radius = Integer.parseInt(args[1]);
                } catch (NumberFormatException ex) {
                    sender.sendMessage("invalid number");
                    return true;
                }
            }

            String wname = getConfig().getString("world", "world");
            genWorld = getServer().getWorld(wname);
            if (genWorld == null) {
                sender.sendMessage("world not found: " + wname);
                return true;
            }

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
            sender.sendMessage(ChatColor.GREEN + "[SpawnPreGen] starting! radius=" + radius + " total=" + total);

            taskid = getServer().getScheduler().scheduleSyncRepeatingTask(this, new Runnable() {
                public void run() {
                    if (!running) return;
                    for (int i = 0; i < pertick; i++) {
                        if (cx > endX) {
                            running = false;
                            sender.sendMessage(ChatColor.GREEN + "[SpawnPreGen] done! generated " + done + " chunks.");
                            return;
                        }
                        genWorld.loadChunk(cx, cz, true);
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

        sender.sendMessage("unknown command");
        return true;
    }
}
