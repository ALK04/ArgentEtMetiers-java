package org.example;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.HashSet;
import java.util.UUID;

public class FactionCommand implements CommandExecutor {

    private final ArgentEtMetiers plugin;
    private final FactionManager manager;
    private final HashMap<UUID, Faction> pendingInvites = new HashMap<>();


    public FactionCommand(ArgentEtMetiers plugin, FactionManager manager) {
        this.plugin = plugin;
        this.manager = manager;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage("Commande réservée aux joueurs.");
            return true;
        }
        Player player = (Player) sender;
        UUID uuid = player.getUniqueId();

        if (args.length == 0) {
            player.sendMessage("§6Commandes Factions disponibles:");
            player.sendMessage("§e/f create <nom> §7- Créer une faction");
            player.sendMessage("§e/f claim §7- Claim un chunk");
            player.sendMessage("§e/f sethome §7- Définir le home de ta faction");
            player.sendMessage("§e/f home §7- Aller au home de ta faction");
            player.sendMessage("§e/f invite <joueur> §7- Inviter un joueur");
            player.sendMessage("§e/f accept §7- Accepter une invitation");
            player.sendMessage("§e/f leave §7- Quitter ta faction");
            player.sendMessage("§e/f setowner <joueur> §7- Transférer le leadership");
            player.sendMessage("§e/f disband §7- Supprimer la faction");
            player.sendMessage("§e/f unclaim §7- Retirer un claim");
            player.sendMessage("§e/f info §7- Voir les infos de ta faction");
            player.sendMessage("§e/f map §7- Afficher les claims autour de vous");
            return true;
        }


        if (args.length == 0) {
            player.sendMessage("§6/f create <nom> §7| §6/f claim §7| §6/f sethome §7| §6/f home §7| §6/f info");
            return true;
        }

        switch (args[0].toLowerCase()) {
            case "create": {
                if (args.length < 2) { player.sendMessage("Usage: /f create <nom>"); return true; }
                String name = args[1].toLowerCase();
                if (manager.getFactionByName(name) != null) {
                    player.sendMessage("§cUne faction existe déjà avec ce nom.");
                    return true;
                }
                manager.createFaction(name, uuid);
                player.sendMessage("§aFaction '" + name + "' créée et vous êtes le chef !");
                return true;
            }
            case "claim": {
                Faction f = findPlayerFaction(uuid);
                if (f == null) { player.sendMessage("§cVous n'êtes dans aucune faction."); return true; }
                if (!f.getOwner().equals(uuid)) { player.sendMessage("§cSeul le chef peut claim."); return true; }

                String chunkKey = FactionManager.chunkKeyFromLocation(player.getLocation());
                if (manager.getFactionByChunkKey(chunkKey) != null) { player.sendMessage("§cCe chunk est déjà claimé."); return true; }

                // coût et free logic
                int free = plugin.getConfig().getInt("factions.free-claims", 10);
                int price = plugin.getConfig().getInt("factions.claim-price", 2000);

                int currentClaims = f.claimCount();
                int toPay = 0;
                if (currentClaims >= free) toPay = price;

                PlayerData pd = plugin.getPlayerData(uuid);
                if (toPay > 0) {
                    if (pd.getBalance() < toPay) {
                        player.sendMessage("§cVous n'avez pas assez d'argent pour claim (coût: " + toPay + "⛃).");
                        return true;
                    }
                    pd.removeBalance(toPay);
                }

                manager.claimChunk(f, chunkKey);
                player.sendMessage("§aChunk claimé ! (" + chunkKey + ") " + (toPay>0 ? "Payé: "+toPay+"⛃" : "Gratuit"));
                return true;
            }
            case "sethome": {
                Faction f = findPlayerFaction(uuid);
                if (f == null) { player.sendMessage("§cVous n'êtes dans aucune faction."); return true; }
                if (!f.getOwner().equals(uuid)) { player.sendMessage("§cSeul le chef peut définir le home."); return true; }
                f.setHome(player.getLocation());
                manager.save();
                player.sendMessage("§aHome de la faction enregistré.");
                return true;
            }
            case "home": {
                Faction f = findPlayerFaction(uuid);
                if (f == null) { player.sendMessage("§cVous n'êtes dans aucune faction."); return true; }
                if (f.getHome() == null) { player.sendMessage("§cHome non défini."); return true; }
                player.teleport(f.getHome());
                player.sendMessage("§aTéléporté au home de la faction.");
                return true;
            }
            case "info": {
                Faction f;
                if (args.length >= 2) f = manager.getFactionByName(args[1]);
                else f = findPlayerFaction(uuid);

                if (f == null) {
                    player.sendMessage("§c⚠ La faction recherchée est introuvable.");
                    return true;
                }

                player.sendMessage("§6§m---------------------------");
                player.sendMessage("§e🏰 Faction: §a" + f.getName());
                player.sendMessage("§e👑 Chef: §b" + Bukkit.getOfflinePlayer(f.getOwner()).getName());
                player.sendMessage("§e🧑‍🤝‍🧑 Membres: §a" + f.getMembers().size());
                player.sendMessage("§e📍 Claims: §a" + f.claimCount());

                // Optionnel: afficher les membres si tu veux un côté RP
                StringBuilder membersList = new StringBuilder("§eListe des membres: §a");
                for (UUID memberUUID : f.getMembers()) {
                    membersList.append(Bukkit.getOfflinePlayer(memberUUID).getName()).append(", ");
                }
                if (!f.getMembers().isEmpty()) membersList.setLength(membersList.length() - 2); // supprime la dernière virgule
                player.sendMessage(membersList.toString());

                player.sendMessage("§6§m---------------------------");
                return true;
            }

            case "invite": {
                if (args.length < 2) { player.sendMessage("Usage: /f invite <player>"); return true; }
                Faction f = findPlayerFaction(uuid);
                if (f == null) { player.sendMessage("§cVous n'êtes dans aucune faction."); return true; }
                if (!f.getOwner().equals(uuid)) { player.sendMessage("§cSeul le chef peut inviter."); return true; }

                OfflinePlayer target = Bukkit.getOfflinePlayer(args[1]);
                pendingInvites.put(target.getUniqueId(), f);
                manager.save(); // facultatif ici car pas encore dans la faction
                player.sendMessage("§aInvitation envoyée à " + target.getName() + " !");
                if (target.isOnline()) {
                    ((Player) target).sendMessage("§aVous avez été invité dans la faction " + f.getName() + ". Tapez /f accept pour rejoindre !");
                }
                return true;
            }
            case "accept": {
                Faction f = pendingInvites.get(uuid);
                if (f == null) {
                    player.sendMessage("§cVous n'avez aucune invitation en attente.");
                    return true;
                }
                f.addMember(uuid);
                manager.save();
                pendingInvites.remove(uuid);
                player.sendMessage("§aVous avez rejoint la faction " + f.getName() + " !");
                return true;
            }


            case "leave": {
                Faction f = findPlayerFaction(uuid);
                if (f == null) { player.sendMessage("§cVous n'êtes dans aucune faction."); return true; }
                if (f.getOwner().equals(uuid)) {
                    player.sendMessage("§cLe chef ne peut pas quitter la faction. Transfère le ownership d'abord ou supprime la faction.");
                    return true;
                }
                f.removeMember(uuid);
                manager.save();
                player.sendMessage("§aVous avez quitté la faction.");
                return true;
            }
            case "setowner": {
                if (args.length < 2) { player.sendMessage("Usage: /f setowner <player>"); return true; }
                Faction f = findPlayerFaction(uuid);
                if (f == null) { player.sendMessage("§cVous n'êtes dans aucune faction."); return true; }
                if (!f.getOwner().equals(uuid)) { player.sendMessage("§cSeul le chef peut transférer le ownership."); return true; }

                OfflinePlayer target = Bukkit.getOfflinePlayer(args[1]);
                if (!f.isMember(target.getUniqueId())) { player.sendMessage("§cLe joueur doit être membre de la faction."); return true; }

                f.setOwner(target.getUniqueId());
                manager.save();
                player.sendMessage("§aVous avez transféré le leadership à " + target.getName() + " !");
                if (target.isOnline()) ((Player) target).sendMessage("§aVous êtes maintenant le chef de la faction " + f.getName() + " !");
                return true;
            }
            case "disband": {
                Faction f = findPlayerFaction(uuid);
                if (f == null) { player.sendMessage("§cVous n'êtes dans aucune faction."); return true; }
                if (!f.getOwner().equals(uuid)) { player.sendMessage("§cSeul le chef peut supprimer la faction."); return true; }

                for (String claim : new HashSet<>(f.getClaims())) {
                    manager.unclaimChunk(f, claim);
                }
                manager.allFactions().remove(f);
                manager.save();
                player.sendMessage("§cFaction supprimée avec succès.");
                return true;
            }

            case "unclaim": {
                Faction f = findPlayerFaction(uuid);
                if (f == null) {
                    player.sendMessage("§cVous n'êtes dans aucune faction.");
                    return true;
                }
                if (!f.getOwner().equals(uuid)) {
                    player.sendMessage("§cSeul le chef peut unclaim un chunk.");
                    return true;
                }

                String chunkKey = FactionManager.chunkKeyFromLocation(player.getLocation());
                if (!f.hasClaim(chunkKey)) {
                    player.sendMessage("§cCe chunk n'est pas claimé par ta faction.");
                    return true;
                }

                // ✅ Utilisation de la méthode du manager pour être sûr de tout nettoyer
                manager.unclaimChunk(f, chunkKey);

                player.sendMessage("§aChunk unclaimé avec succès !");
                return true;
            }

            case "map": {
                int width = 11;  // largeur de la carte
                int height = 5;  // hauteur de la carte

                int playerChunkX = player.getLocation().getChunk().getX();
                int playerChunkZ = player.getLocation().getChunk().getZ();
                String worldName = player.getWorld().getName();

                int startX = playerChunkX - width / 2;
                int startZ = playerChunkZ - height / 2;

                player.sendMessage("§6--- Carte des claims autour de vous ---");

                for (int dz = 0; dz < height; dz++) {
                    StringBuilder line = new StringBuilder();
                    for (int dx = 0; dx < width; dx++) {
                        int cx = startX + dx;
                        int cz = startZ + dz;

                        // clé correcte avec le nom du monde
                        String key = FactionManager.chunkKeyFromCoords(worldName, cx, cz);
                        Faction claimFaction = manager.getFactionByChunkKey(key);

                        if (cx == playerChunkX && cz == playerChunkZ) {
                            line.append("§bP "); // position du joueur
                        } else if (claimFaction != null) {
                            // première lettre de la faction en couleur
                            line.append("§c").append(claimFaction.getName().charAt(0)).append(" ");
                        } else {
                            line.append("§7- "); // chunk non claimé
                        }
                    }
                    player.sendMessage(line.toString());
                }
                return true;
            }



            default:
                player.sendMessage("Commande inconnue.");
                return true;
        }
    }

    private Faction findPlayerFaction(UUID uuid) {
        for (Faction f : manager.allFactions()) {
            if (f.isMember(uuid)) return f;
        }
        return null;
    }
}
