package org.example;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scoreboard.DisplaySlot;
import org.bukkit.scoreboard.Objective;
import org.bukkit.scoreboard.Scoreboard;


public class TablistManager {

    private final JavaPlugin plugin;

    public TablistManager(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    public void setupSidebarForPlayer(Player player) {
        Scoreboard board = Bukkit.getScoreboardManager().getNewScoreboard();
        Objective obj = board.registerNewObjective("sidebar", "dummy", "§6≡ Infos Joueur ≡");
        obj.setDisplaySlot(DisplaySlot.SIDEBAR);

        new BukkitRunnable() {
            @Override
            public void run() {
                if (!player.isOnline()) {
                    this.cancel();
                    return;
                }

                PlayerData data = ArgentEtMetiers.getInstance().getPlayerData(player.getUniqueId());

                board.getEntries().forEach(board::resetScores);

                obj.getScore("§eBanque: §a" + formatNumber(data.getBalance()) + "⛃").setScore(3);
                obj.getScore("§eMétier: §a" + (data.getJob() != null ? data.getJob().getDisplay() : "Aucun")).setScore(2);
                obj.getScore("§eNiveau: §a" + data.getLevel()).setScore(1);
            }
        }.runTaskTimer(plugin, 0, 20);

        player.setScoreboard(board);
    }

    private String formatNumber(double amount) {
        return String.format("%,.0f", amount).replace(",", " ");
    }
}
