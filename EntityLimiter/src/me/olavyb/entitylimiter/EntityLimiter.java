package me.olavyb.entitylimiter;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.bukkit.ChatColor;
import org.bukkit.Chunk;
import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Item;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

// EntityLimiter - removes excess mobs and items per chunk
// mobs are expensive, each one ticks every game tick
// 200 cows in a chunk will destroy your TPS
// by olavyb 2013

public class EntityLimiter extends JavaPlugin {

    private Set<String> limitedTypes = new HashSet<String>();
    private int maxMobs = 50;
    private int maxItems = 30;
    private boolean doItems = true;

    private int taskid = -1;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        reloadSettings();
        startTask();
        getLogger().info("EntityLimiter enabled. mob limit=" + maxMobs + " item limit=" + maxItems);
    }

    @Override
    public void onDisable() {
        if (taskid != -1) {
            getServer().getScheduler().cancelTask(taskid);
        }
        getLogger().info("EntityLimiter disabled");
    }

    private void reloadSettings() {
        maxMobs = getConfig().getInt("max-mobs-per-chunk", 50);
        maxItems = getConfig().getInt("max-items-per-chunk", 30);
        doItems = getConfig().getBoolean("limit-items", true);

        limitedTypes.clear();
        List<String> types = getConfig().getStringList("limited-types");

        if (types != null && types.size() > 0) {
            for (String t : types) {
                limitedTypes.add(t.toUpperCase());
            }
        } else {
            // no config, use defaults
            limitedTypes.add("COW");
            limitedTypes.add("SHEEP");
            limitedTypes.add("PIG");
            limitedTypes.add("CHICKEN");
            limitedTypes.add("ZOMBIE");
            limitedTypes.add("SKELETON");
            limitedTypes.add("CREEPER");
            limitedTypes.add("SPIDER");
        }
    }

    private void startTask() {
        final long interval = getConfig().getLong("check-interval", 100L);

        taskid = getServer().getScheduler().scheduleSyncRepeatingTask(this, new Runnable() {
            public void run() {
                scanWorlds();
            }
        }, 200L, interval);
    }

    private void scanWorlds() {
        for (World world : getServer().getWorlds()) {
            Chunk[] loaded = world.getLoadedChunks();
            for (Chunk c : loaded) {
                checkChunk(c);
            }
        }
    }

    private void checkChunk(Chunk chunk) {
        Entity[] ents = chunk.getEntities();

        // count mobs and items separately
        int mobCount = 0;
        int itemCount = 0;

        for (Entity e : ents) {
            if (e instanceof Item) {
                itemCount++;
            } else if (e instanceof LivingEntity && !(e instanceof Player)) {
                String typeName = e.getType().toString();
                if (limitedTypes.contains(typeName)) {
                    mobCount++;
                }
            }
        }

        // remove excess mobs, starting from end of array
        // idk why end, just seems like the newer ones are there
        if (mobCount > maxMobs) {
            int toKill = mobCount - maxMobs;
            int killed = 0;
            for (int i = ents.length - 1; i >= 0 && killed < toKill; i--) {
                Entity e = ents[i];
                if (e instanceof LivingEntity && !(e instanceof Player)) {
                    if (limitedTypes.contains(e.getType().toString())) {
                        e.remove();
                        killed++;
                    }
                }
            }
        }

        // remove excess items
        if (doItems && itemCount > maxItems) {
            int toRemove = itemCount - maxItems;
            int removed = 0;
            for (int i = ents.length - 1; i >= 0 && removed < toRemove; i--) {
                if (ents[i] instanceof Item) {
                    ents[i].remove();
                    removed++;
                }
            }
        }
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!cmd.getName().equalsIgnoreCase("elcheck")) return false;

        if (!(sender instanceof Player)) {
            sender.sendMessage("only players can use this");
            return true;
        }

        Player p = (Player) sender;
        Chunk chunk = p.getLocation().getChunk();
        Entity[] ents = chunk.getEntities();

        int mobs = 0;
        int items = 0;
        int other = 0;

        for (Entity e : ents) {
            if (e instanceof Item) {
                items++;
            } else if (e instanceof LivingEntity) {
                mobs++;
            } else {
                other++;
            }
        }

        p.sendMessage(ChatColor.YELLOW + "=== EntityLimiter chunk info ===");
        p.sendMessage("chunk: " + chunk.getX() + ", " + chunk.getZ());
        p.sendMessage("living entities (incl players): " + mobs);
        p.sendMessage("dropped items: " + items);
        p.sendMessage("other: " + other);
        p.sendMessage("limits: mobs=" + maxMobs + " items=" + maxItems);

        return true;
    }
}
