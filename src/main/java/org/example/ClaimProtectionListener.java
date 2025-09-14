package org.example;

import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.entity.Player;

public class ClaimProtectionListener implements Listener {

    private final FactionManager manager;

    public ClaimProtectionListener(FactionManager manager) {
        this.manager = manager;
    }

    private String chunkKey(Location loc) {
        return FactionManager.chunkKeyFromLocation(loc);
    }

    @EventHandler
    public void onBreak(BlockBreakEvent e) {
        Player p = e.getPlayer();
        String key = chunkKey(e.getBlock().getLocation());
        Faction f = manager.getFactionByChunkKey(key);
        if (f == null) return;
        if (!f.isOwnerOrMember(p.getUniqueId()) && !p.isOp()) {
            e.setCancelled(true);
            p.sendMessage("§cCe chunk est claimé par la faction: " + f.getName());
        }
    }

    @EventHandler
    public void onPlace(BlockPlaceEvent e) {
        Player p = e.getPlayer();
        String key = chunkKey(e.getBlock().getLocation());
        Faction f = manager.getFactionByChunkKey(key);
        if (f == null) return;
        if (!f.isOwnerOrMember(p.getUniqueId()) && !p.isOp()) {
            e.setCancelled(true);
            p.sendMessage("§cCe chunk est claimé par la faction: " + f.getName());
        }
    }

    @EventHandler
    public void onCreatureSpawn(CreatureSpawnEvent e) {
        Location loc = e.getLocation();
        String key = chunkKey(loc);

        Faction f = manager.getFactionByChunkKey(key);
        if (f == null) return;

        // 👉 Ici on bloque seulement si c'est un claim spécial (spawn/admin),
        // pas dans les claims normaux des joueurs
        if (f.getName().equalsIgnoreCase("SPAWN")) {
            e.setCancelled(true);
        }
    }

    @EventHandler
    public void onPvP(EntityDamageByEntityEvent e) {
        if (!(e.getEntity() instanceof Player) || !(e.getDamager() instanceof Player)) return;
        Player victim = (Player) e.getEntity();
        Player attacker = (Player) e.getDamager();
        String k1 = chunkKey(victim.getLocation());
        String k2 = chunkKey(attacker.getLocation());
        Faction f1 = manager.getFactionByChunkKey(k1);
        Faction f2 = manager.getFactionByChunkKey(k2);

        // If either location is in a claimed chunk and it's same faction or not, disable PvP
        if ((f1 != null && !f1.isOwnerOrMember(attacker.getUniqueId())) ||
                (f2 != null && !f2.isOwnerOrMember(attacker.getUniqueId()))) {
            e.setCancelled(true);
            attacker.sendMessage("§cPvP désactivé dans les zones claimées.");
        }
    }
}
