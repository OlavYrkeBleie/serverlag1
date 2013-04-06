package me.olavyb.entitylimiter;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.bukkit.Chunk;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Item;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

// EntityLimiter - removes excess mobs and dropped items per chunk
// by olavyb
// added /elcheck command to diagnose lag chunks

public class EntityLimiter extends JavaPlugin {

    private Set<String> limitedTypes = new HashSet<String>();
    private int maxMobs  = 50;
    private int maxItems = 30;
    private boolean doItems = true;
    private boolean skipPlayerChunks = true; // dont cull chunks a player is standing in
    private int taskid = -1;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        loadSettings();
        startTask();
        getLogger().info("EntityLimiter enabled. mob limit=" + maxMobs);
    }

    @Override
    public void onDisable() {
        if (taskid != -1) {
            getServer().getScheduler().cancelTask(taskid);
        }
        getLogger().info("EntityLimiter disabled");
    }

    @Override
    public boolean onCommand(org.bukkit.command.CommandSender sender, org.bukkit.command.Command cmd, String label, String[] args) {
        if (!cmd.getName().equalsIgnoreCase("elcheck")) return false;
        if (!(sender instanceof Player)) { sender.sendMessage("players only"); return true; }
        Player p = (Player) sender;
        Chunk chunk = p.getLocation().getChunk();
        Entity[] ents = chunk.getEntities();
        int mobs = 0, items = 0, other = 0;
        for (Entity e : ents) {
            if (e instanceof Item) items++;
            else if (e instanceof LivingEntity) mobs++;
            else other++;
        }
        p.sendMessage("chunk " + chunk.getX() + "," + chunk.getZ() + ": mobs=" + mobs + " items=" + items + " other=" + other);
        return true;
    }

    private void loadSettings() {
        maxMobs           = getConfig().getInt("max-mobs-per-chunk", 50);
        maxItems          = getConfig().getInt("max-items-per-chunk", 30);
        doItems           = getConfig().getBoolean("limit-items", true);
        skipPlayerChunks  = getConfig().getBoolean("skip-player-chunks", true);

        limitedTypes.clear();
        List<String> types = getConfig().getStringList("limited-types");
        if (types != null && types.size() > 0) {
            for (String t : types) limitedTypes.add(t.toUpperCase());
        } else {
            limitedTypes.add("COW"); limitedTypes.add("SHEEP");
            limitedTypes.add("PIG"); limitedTypes.add("CHICKEN");
            limitedTypes.add("ZOMBIE"); limitedTypes.add("SKELETON");
            limitedTypes.add("CREEPER"); limitedTypes.add("SPIDER");
        }
    }

    private void startTask() {
        final long interval = getConfig().getLong("check-interval", 100L);
        taskid = getServer().getScheduler().scheduleSyncRepeatingTask(this, new Runnable() {
            public void run() {
                scanAll();
            }
        }, 100L, interval);
    }

    private void scanAll() {
        for (World w : getServer().getWorlds()) {
            for (Chunk c : w.getLoadedChunks()) {
                // skip chunks with players in them to avoid removing mobs they're fighting
                if (skipPlayerChunks && hasPlayer(c)) continue;
                checkChunk(c);
            }
        }
    }

    // check if any player is in this chunk
    private boolean hasPlayer(Chunk chunk) {
        for (Entity e : chunk.getEntities()) {
            if (e instanceof Player) return true;
        }
        return false;
    }

    private void checkChunk(Chunk chunk) {
        Entity[] ents = chunk.getEntities();
        int mobs = 0, items = 0;

        for (Entity e : ents) {
            if (e instanceof Item) {
                items++;
            } else if (e instanceof LivingEntity && !(e instanceof Player)) {
                if (limitedTypes.contains(e.getType().toString())) mobs++;
            }
        }

        if (mobs > maxMobs) {
            int toKill = mobs - maxMobs;
            int killed = 0;
            for (int i = ents.length - 1; i >= 0 && killed < toKill; i--) {
                Entity e = ents[i];
                if (e instanceof LivingEntity && !(e instanceof Player)
                        && limitedTypes.contains(e.getType().toString())) {
                    e.remove(); killed++;
                }
            }
        }

        if (doItems && items > maxItems) {
            int toRemove = items - maxItems;
            int removed = 0;
            for (int i = ents.length - 1; i >= 0 && removed < toRemove; i--) {
                if (ents[i] instanceof Item) { ents[i].remove(); removed++; }
            }
        }
    }
}
