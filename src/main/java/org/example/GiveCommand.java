package org.example;

import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

public class GiveCommand implements CommandExecutor {

    private final ArgentEtMetiers plugin;

    public GiveCommand(ArgentEtMetiers plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage("§cCette commande doit être utilisée par un joueur.");
            return true;
        }

        Player player = (Player) sender;

        if (!player.isOp()) {
            player.sendMessage("§cTu n'as pas la permission.");
            return true;
        }

        if (args.length != 2) {
            player.sendMessage("§cUsage: /givemoney <joueur> <montant>");
            return true;
        }

        Player target = Bukkit.getPlayer(args[0]);
        if (target == null) {
            player.sendMessage("§cJoueur introuvable.");
            return true;
        }

        double montant;
        try {
            montant = Double.parseDouble(args[1]);
            if (montant <= 0) throw new NumberFormatException();
        } catch (NumberFormatException e) {
            player.sendMessage("§cLe montant doit être un nombre positif.");
            return true;
        }

        // On ajoute l'argent au joueur
        PlayerData targetData = plugin.getPlayerData(target.getUniqueId());
        targetData.addBalance(montant);

        player.sendMessage("§aVous avez donné §e" + montant + "§a à " + target.getName());
        target.sendMessage("§aVous avez reçu §e" + montant + "§a !");
        return true;
    }
}
