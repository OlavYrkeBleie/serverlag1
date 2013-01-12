package me.olavyb.entitylimiter;

import org.bukkit.Chunk;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

// EntityLimiter - kills excess mobs per chunk
// each mob takes CPU every tick so too many = lag
// by olavyb

public class EntityLimiter extends JavaPlugin {

    // max mobs per chunk before we start removing
    private static final int MAX_MOBS = 50;

    private int taskid = -1;

    @Override
    public void onEnable() {
        startTask();
        getLogger().info("EntityLimiter enabled. max " + MAX_MOBS + " mobs per chunk");
    }

    @Override
    public void onDisable() {
        if (taskid != -1) {
            getServer().getScheduler().cancelTask(taskid);
        }
        getLogger().info("EntityLimiter disabled");
    }

    private void startTask() {
        // run every 5 seconds
        taskid = getServer().getScheduler().scheduleSyncRepeatingTask(this, new Runnable() {
            public void run() {
                scan();
            }
        }, 100L, 100L);
    }

    private void scan() {
        for (World world : getServer().getWorlds()) {
            for (Chunk chunk : world.getLoadedChunks()) {
                checkChunk(chunk);
            }
        }
    }

    private void checkChunk(Chunk chunk) {
        Entity[] ents = chunk.getEntities();
        int count = 0;

        // count non-player mobs
        for (Entity e : ents) {
            if (e instanceof LivingEntity && !(e instanceof Player)) {
                count++;
            }
        }

        if (count <= MAX_MOBS) return;

        // kill the extras, from end of array
        int toKill = count - MAX_MOBS;
        int killed = 0;
        for (int i = ents.length - 1; i >= 0 && killed < toKill; i--) {
            Entity e = ents[i];
            if (e instanceof LivingEntity && !(e instanceof Player)) {
                e.remove();
                killed++;
            }
        }
    }
}
