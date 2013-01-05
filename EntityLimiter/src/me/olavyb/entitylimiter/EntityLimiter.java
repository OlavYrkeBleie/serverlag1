package me.olavyb.entitylimiter;

import org.bukkit.plugin.java.JavaPlugin;

// EntityLimiter - kills excess mobs/items in overloaded chunks
// tick lag is mostly from too many entities being processed each tick
// wip

public class EntityLimiter extends JavaPlugin {

    @Override
    public void onEnable() {
        getLogger().info("EntityLimiter enabled (wip)");
    }

    @Override
    public void onDisable() {
        getLogger().info("EntityLimiter disabled");
    }
}
