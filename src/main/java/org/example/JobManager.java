package org.example;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.boss.BarColor;
import org.bukkit.boss.BarStyle;
import org.bukkit.boss.BossBar;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.enchantment.EnchantItemEvent;
import org.bukkit.event.inventory.BrewEvent;
import org.bukkit.event.player.PlayerFishEvent;
import org.bukkit.event.entity.EntityDeathEvent;

import java.util.*;

public class JobManager implements CommandExecutor, Listener {

    private final ArgentEtMetiers plugin;
    private final Map<UUID, BossBar> xpBars = new HashMap<>();
    private final Map<UUID, Integer> removeTasks = new HashMap<>();

    public JobManager(ArgentEtMetiers plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!(sender instanceof Player)) return false;
        Player player = (Player) sender;
        PlayerData data = plugin.getPlayerData(player.getUniqueId());

        if (cmd.getName().equalsIgnoreCase("setjob")) {
            if (args.length != 1) {
                player.sendMessage("§cUsage : /setjob <métier>");
                return true;
            }
            if (data.getJob() != null) {
                player.sendMessage("§cVous avez déjà un métier ! (/leavejob pour quitter)");
                return true;
            }

            try {
                Job job = Job.valueOf(args[0].toUpperCase());
                data.setJob(job);
                player.sendMessage("§aVous êtes maintenant §e" + job.getDisplay());
            } catch (IllegalArgumentException e) {
                player.sendMessage("§cMétier introuvable !");
            }
            return true;
        }

        if (cmd.getName().equalsIgnoreCase("leavejob")) {
            if (data.getJob() == null) {
                player.sendMessage("§cVous n’avez pas de métier.");
                return true;
            }
            player.sendMessage("§eVous avez quitté votre métier : " + data.getJob().getDisplay());
            data.setJob(null);
            return true;
        }

        if (cmd.getName().equalsIgnoreCase("skill")) {
            if (data.getJob() == null) {
                player.sendMessage("§cVous n’avez pas de métier.");
                return true;
            }
            int xp = data.getXp();
            int level = data.getLevel();
            int nextLevelXp = getXpRequirement(level + 1);

            player.sendMessage("§6Métier : " + data.getJob().getDisplay());
            player.sendMessage("§aNiveau : §e" + level);
            player.sendMessage("§aXP : §e" + xp + " / " + nextLevelXp);
            return true;
        }

        return false;
    }

    // Gestion XP pour métiers
    @EventHandler
    public void onBlockBreak(BlockBreakEvent event) {
        Player player = event.getPlayer();
        PlayerData data = plugin.getPlayerData(player.getUniqueId());
        if (data.getJob() == null) return;

        Job job = data.getJob();
        Material block = event.getBlock().getType();

        switch (job) {
            case LUMBERJACK: // bûcheron
                if (block.toString().contains("LOG")) giveXp(player, data, 1);
                break;
            case MINER: // mineur
                if (block.toString().contains("ORE") &&
                        !player.getInventory().getItemInMainHand().containsEnchantment(Enchantment.SILK_TOUCH)) {
                    giveXp(player, data, 1);
                }
                break;
            case FARMER: // agriculteur
                Set<Material> crops = new HashSet<>(Arrays.asList(
                        Material.WHEAT, Material.CARROTS, Material.POTATOES,
                        Material.MELON, Material.PUMPKIN, Material.BAMBOO, Material.SUGAR_CANE
                ));
                if (crops.contains(block)) giveXp(player, data, 1);
                break;
        }
    }

    @EventHandler
    public void onFish(PlayerFishEvent event) {
        Player player = event.getPlayer();
        PlayerData data = plugin.getPlayerData(player.getUniqueId());
        if (data.getJob() == Job.FISHER && event.getCaught() != null) {
            giveXp(player, data, 1);
        }
    }

    @EventHandler
    public void onEnchant(EnchantItemEvent event) {
        Player player = event.getEnchanter();
        PlayerData data = plugin.getPlayerData(player.getUniqueId());
        if (data.getJob() == Job.ENCHANTER) {
            giveXp(player, data, 1);
        }
    }

    @EventHandler
    public void onBrew(BrewEvent event) {
        if (event.getContents().getViewers().isEmpty()) return;
        Player player = (Player) event.getContents().getViewers().get(0);
        PlayerData data = plugin.getPlayerData(player.getUniqueId());
        if (data.getJob() == Job.ALCHEMIST) {
            giveXp(player, data, 1);
        }
    }

    @EventHandler
    public void onKill(EntityDeathEvent event) {
        if (!(event.getEntity().getKiller() instanceof Player)) return;
        Player killer = event.getEntity().getKiller();
        PlayerData data = plugin.getPlayerData(killer.getUniqueId());
        if (data.getJob() == Job.HUNTER) {
            giveXp(killer, data, 1);
        }
    }

    // Gestion XP et Level UP avec BossBar
    private void giveXp(Player player, PlayerData data, int amount) {
        data.addXp(amount);

        int xp = data.getXp();
        int level = data.getLevel();
        int requirement = getXpRequirement(level + 1);

        // +1 monnaie à chaque action métier
        data.addBalance(1);

        // ✅ Récupérer ou créer la BossBar unique du joueur
        BossBar bar = xpBars.get(player.getUniqueId());
        if (bar == null) {
            bar = Bukkit.createBossBar("", BarColor.GREEN, BarStyle.SEGMENTED_10);
            bar.addPlayer(player);
            xpBars.put(player.getUniqueId(), bar);
        }

        // Mise à jour de la barre
        double progress = (double) xp / requirement;
        if (progress > 1) progress = 1;
        bar.setTitle("§aXP " + data.getJob().getDisplay() + " §7: §e" + xp + "§6 / §e" + requirement);
        bar.setProgress(progress);

        // Annuler une éventuelle suppression planifiée
        if (removeTasks.containsKey(player.getUniqueId())) {
            Bukkit.getScheduler().cancelTask(removeTasks.get(player.getUniqueId()));
        }

        // Planifier la suppression après 3 secondes si plus d’XP gagné
        final BossBar finalBar = bar; // ✅ solution "effectively final"
        int taskId = Bukkit.getScheduler().runTaskLater(plugin, () -> {
            finalBar.removeAll();
            xpBars.remove(player.getUniqueId());
            removeTasks.remove(player.getUniqueId());
        }, 60L).getTaskId();

        removeTasks.put(player.getUniqueId(), taskId);

        // Vérification du level up
        if (xp >= requirement && level < 20) {
            data.resetXp();
            data.levelUp();
            player.sendMessage("§6[§aMétiers§6] §aBravo ! Vous êtes maintenant niveau " + data.getLevel() + " !");
        }
    }


    private int getXpRequirement(int level) {
        switch (level) {
            case 2: return 100;
            case 3: return 200;
            case 4: return 500;
            case 5: return 1000;
            case 10: return 4000;
            case 20: return 10000;
            default: return level * 100;
        }
    }
}
