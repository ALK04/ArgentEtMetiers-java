package org.example;

import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.text.DecimalFormat;

public class EconomyManager implements CommandExecutor {

    private final ArgentEtMetiers plugin;

    public EconomyManager(ArgentEtMetiers plugin) {
        this.plugin = plugin;
    }

    private String formatMoney(double amount) {
        DecimalFormat df = new DecimalFormat("#,###");
        return df.format(amount).replace(",", ".");
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!(sender instanceof Player)) return false;
        Player player = (Player) sender;
        PlayerData data = plugin.getPlayerData(player.getUniqueId());

        if (cmd.getName().equalsIgnoreCase("bank")) {
            Player target = player;
            if (args.length == 1) {
                Player t = Bukkit.getPlayer(args[0]);
                if (t != null) target = t;
            }
            PlayerData targetData = plugin.getPlayerData(target.getUniqueId());
            player.sendMessage("§6Solde de §e" + target.getName() + "§6 : §e" + formatMoney(targetData.getBalance()) + "⛃");
            return true;
        }

        if (cmd.getName().equalsIgnoreCase("paid")) {
            if (args.length != 2) {
                player.sendMessage("§cUsage : /paid <montant> <joueur>");
                return true;
            }
            try {
                double amount = Double.parseDouble(args[0]);
                if (amount <= 0) {
                    player.sendMessage("§cMontant invalide !");
                    return true;
                }
                if (data.getBalance() < amount) {
                    player.sendMessage("§cPas assez d’argent !");
                    return true;
                }
                Player target = Bukkit.getPlayer(args[1]);
                if (target == null) {
                    player.sendMessage("§cJoueur introuvable !");
                    return true;
                }

                PlayerData targetData = plugin.getPlayerData(target.getUniqueId());
                data.removeBalance(amount);
                targetData.addBalance(amount);

                String formattedAmount = formatMoney(amount);
                player.sendMessage("§aVous avez payé §e" + formattedAmount + "⛃ §aà " + target.getName());
                target.sendMessage("§aVous avez reçu §e" + formattedAmount + "⛃ §ade " + player.getName());

            } catch (NumberFormatException e) {
                player.sendMessage("§cMontant invalide !");
            }
            return true;
        }

        return false;
    }
}
