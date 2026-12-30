package me.knight.catcher;

import org.bukkit.entity.AbstractWindCharge;
import org.bukkit.entity.EnderPearl;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.ProjectileLaunchEvent;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.util.Vector;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class KnightCatch extends JavaPlugin implements Listener {
    private record Thrown(EnderPearl pearl, long time) {}
    private final Map<UUID, Thrown> pearls = new HashMap<>();

    @Override
    public void onEnable() {
        saveDefaultConfig();
        getServer().getPluginManager().registerEvents(this, this);
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onLaunch(ProjectileLaunchEvent event) {
        if (!(event.getEntity().getShooter() instanceof Player player)) return;

        if (event.getEntity() instanceof EnderPearl pearl) {
            pearls.put(player.getUniqueId(), new Thrown(pearl, System.currentTimeMillis()));
            return;
        }
        if (!(event.getEntity() instanceof AbstractWindCharge charge)) return;

        Thrown thrown = pearls.remove(player.getUniqueId());
        if (thrown == null || !thrown.pearl().isValid()) return;
        if (System.currentTimeMillis() - thrown.time() > getConfig().getLong("window-ms", 600)) return;

        // Run right after the charge spawns (same tick), so there is no travel time
        getServer().getScheduler().runTask(this, () -> {
            EnderPearl pearl = thrown.pearl();
            if (!charge.isValid() || !pearl.isValid() || !charge.getWorld().equals(pearl.getWorld())) return;
            Vector back = pearl.getVelocity();
            if (back.lengthSquared() > 0) back.normalize().multiply(getConfig().getDouble("offset", 0.4));
            charge.teleport(pearl.getLocation().subtract(back));
            charge.explode();
        });
    }
}
