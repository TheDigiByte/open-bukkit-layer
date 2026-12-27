// SPDX-License-Identifier: Apache-2.0
package org.openbukkit.examples.probe;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.TreeMap;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.ItemSpawnEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.plugin.Plugin;

/** What a bot plugin's player did and what happened to it, without the numbers its AI rolls. */
final class BotProbe implements Listener {
    private final String name;
    private Location start;
    private double farthest;
    private boolean turned;
    private int hits;
    private int hurt;
    private int deaths;
    private int quits;
    private final Map<String, Integer> dropped = new TreeMap<>();
    private final Map<String, Integer> spawned = new TreeMap<>();

    BotProbe(Plugin plugin, String name) {
        this.name = name;
        Bukkit.getPluginManager().registerEvents(this, plugin);
        Bukkit.getScheduler().runTaskTimer(plugin, this::look, 1, 1);
    }

    private void look() {
        Player p = Bukkit.getPlayerExact(name);
        if (p == null) {
            return;
        }
        Location at = p.getLocation();
        if (start == null) {
            start = at;
        } else if (at.getWorld() == start.getWorld()) {
            farthest = Math.max(farthest, at.distance(start));
            turned |= at.getYaw() != start.getYaw();
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    void hit(EntityDamageByEntityEvent e) {
        if (e.getDamager().getName().equals(name)) {
            hits++;
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    void hurt(EntityDamageEvent e) {
        if (e.getEntity().getName().equals(name)) {
            hurt++;
        }
    }

    @EventHandler(priority = EventPriority.MONITOR)
    void died(PlayerDeathEvent e) {
        if (e.getEntity().getName().equals(name)) {
            deaths++;
            e.getDrops().forEach(i -> dropped.merge(i.getType().name(), i.getAmount(), Integer::sum));
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    void spawned(ItemSpawnEvent e) {
        Item item = e.getEntity();
        if (start == null
                || e.getLocation().getWorld() != start.getWorld()
                || e.getLocation().distance(start) > 40) {
            return; // the world's own drops
        }
        spawned.merge(item.getItemStack().getType().name(), item.getItemStack().getAmount(), Integer::sum);
    }

    @EventHandler
    void left(PlayerQuitEvent e) {
        if (e.getPlayer().getName().equals(name)) {
            quits++;
        }
    }

    Map<String, Object> result() {
        Map<String, Object> m = new LinkedHashMap<>();
        Player p = Bukkit.getPlayerExact(name);
        m.put("inventory", p == null ? null : ScenarioProbe.items(p.getInventory()));
        m.put("walked", farthest > 3);
        m.put("turned", turned);
        m.put("hits", hits > 1);
        m.put("hurt", hurt > 0);
        m.put("deaths", deaths);
        m.put("quits", quits);
        m.put("dropped", dropped);
        m.put("spawned", spawned);
        Bukkit.getLogger().info("bot " + name + ": farthest " + farthest + ", hits " + hits + ", hurt " + hurt);
        return m;
    }
}
