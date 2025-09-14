package org.example;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

public class JobsGUI implements CommandExecutor, Listener {

    private final ArgentEtMetiers plugin;

    public JobsGUI(ArgentEtMetiers plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!(sender instanceof Player)) return false;
        Player player = (Player) sender;

        Inventory inv = Bukkit.createInventory(null, 9, "§6Choisis ton métier");

        for (Job job : Job.values()) {
            ItemStack item = new ItemStack(getIcon(job));
            ItemMeta meta = item.getItemMeta();
            meta.setDisplayName(job.getDisplay());
            if (plugin.getPlayerData(player.getUniqueId()).getJob() == job) {
                meta.addEnchant(Enchantment.UNBREAKING, 1, true);
                meta.addItemFlags(ItemFlag.HIDE_ENCHANTS);
            }
            item.setItemMeta(meta);
            inv.addItem(item);
        }

        player.openInventory(inv);
        return true;
    }

    private Material getIcon(Job job) {
        switch (job) {
            case LUMBERJACK: return Material.OAK_LOG;
            case MINER: return Material.IRON_PICKAXE;
            case HUNTER: return Material.BOW;
            case FISHER: return Material.FISHING_ROD;
            case FARMER: return Material.WHEAT;
            case ENCHANTER: return Material.ENCHANTING_TABLE;
            case ALCHEMIST: return Material.BREWING_STAND;
        }
        return Material.BOOK;
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player)) return;
        Player player = (Player) event.getWhoClicked();
        if (!event.getView().getTitle().equals("§6Choisis ton métier")) return;

        event.setCancelled(true);
        ItemStack clicked = event.getCurrentItem();
        if (clicked == null || !clicked.hasItemMeta()) return;

        String name = clicked.getItemMeta().getDisplayName();
        for (Job job : Job.values()) {
            if (job.getDisplay().equals(name)) {
                PlayerData data = plugin.getPlayerData(player.getUniqueId());
                if (data.getJob() != null) {
                    player.sendMessage("§cVous avez déjà un métier !");
                    return;
                }
                data.setJob(job);
                player.closeInventory();
                player.sendMessage("§aVous êtes maintenant §e" + job.getDisplay());
                return;
            }
        }
    }
}
