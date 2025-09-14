package org.example;

import org.bukkit.Location;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.entity.Villager;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.NamespacedKey;

public class VendorCommand implements CommandExecutor {

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) return false;

        Location loc = player.getLocation();
        Villager villager = (Villager) player.getWorld().spawnEntity(loc, EntityType.VILLAGER);

        villager.setCustomName("§aMarchand");
        villager.setCustomNameVisible(true);
        villager.setInvulnerable(true); // invincible aux coups
        villager.setAI(false); // immobile
        villager.setCollidable(false); // on ne peut pas le pousser
        villager.setProfession(Villager.Profession.FARMER);

        // Tag pour identifier le marchand
        villager.getPersistentDataContainer().set(
                new NamespacedKey(ArgentEtMetiers.getInstance(), "vendor"),
                PersistentDataType.STRING, "true"
        );

        player.sendMessage("§aVillageois marchand créé !");
        return true;
    }
}
