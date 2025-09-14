package org.example;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.entity.Villager;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.NamespacedKey;

import java.util.ArrayList;
import java.util.List;

public class VendorListener implements Listener {

    @EventHandler
    public void onClickVendor(PlayerInteractEntityEvent event) {
        if (!(event.getRightClicked() instanceof Villager villager)) return;

        // Vérifie si c'est bien notre marchand
        String isVendor = villager.getPersistentDataContainer()
                .get(new NamespacedKey(ArgentEtMetiers.getInstance(), "vendor"), PersistentDataType.STRING);
        if (isVendor == null) return;

        event.setCancelled(true); // empêche le commerce vanilla

        Player player = event.getPlayer();
        Inventory inv = Bukkit.createInventory(null, 54, "§6Marchand");

        // --------------------
        // Produits au centre
        // --------------------
        addVendorItem(inv, 19, Material.CARROT, "Carottes x64", "carrot");
        addVendorItem(inv, 20, Material.POTATO, "Patates x64", "potato");
        addVendorItem(inv, 21, Material.WHEAT, "Blé x64", "wheat");
        addVendorItem(inv, 22, Material.SUGAR_CANE, "Canne à sucre x64", "sugar");
        addVendorItem(inv, 23, Material.BAMBOO, "Bambou x64", "bamboo");
        addVendorItem(inv, 24, Material.PUMPKIN, "Citrouille x64", "pumpkin");
        addVendorItem(inv, 25, Material.MELON, "Pastèque x64", "watermelon");
        addVendorItem(inv, 29, Material.COCOA_BEANS, "Graine de cacao x64", "cocoa_beans");
        addVendorItem(inv, 30, Material.CACTUS, "Cactus x64", "cactus");
        addVendorItem(inv, 31, Material.NETHER_WART, "Verrue du Nether x64", "nether_wart");
        addVendorItem(inv, 32, Material.SWEET_BERRIES, "Baies x64", "sweet_berries");
        addVendorItem(inv, 33, Material.CHORUS_FRUIT, "Chorus Fruit x64", "chorus_fruit");

        // --------------------
        // Panneau explicatif (en haut à droite)
        // --------------------
        inv.setItem(8, createInfoItem());

        // Ouvre l'inventaire
        player.openInventory(inv);
    }

    private void addVendorItem(Inventory inv, int slot, Material mat, String name, String key) {
        int buyPrice = ArgentEtMetiers.getInstance().getBuyPrice(key);
        int sellPrice = ArgentEtMetiers.getInstance().getSellPrice(key);
        inv.setItem(slot, createVendorItem(mat, "§e" + name, key, buyPrice, sellPrice));
    }

    private ItemStack createVendorItem(Material mat, String name, String key, int buyPrice, int sellPrice) {
        ItemStack item = new ItemStack(mat, 64);
        ItemMeta meta = item.getItemMeta();

        meta.setDisplayName(name);

        List<String> lore = new ArrayList<>();
        lore.add("§7§m-------------------");
        lore.add("§eClic gauche: §cAcheter pour " + buyPrice + "⛃");
        lore.add("§eClic droit: §aVendre pour " + sellPrice + "⛃");
        lore.add("§7§m-------------------");

        meta.setLore(lore);

        meta.getPersistentDataContainer().set(
                new NamespacedKey(ArgentEtMetiers.getInstance(), "vendor_item"),
                PersistentDataType.STRING, key
        );

        item.setItemMeta(meta);
        return item;
    }

    private ItemStack createInfoItem() {
        ItemStack item = new ItemStack(Material.OAK_SIGN, 1);
        ItemMeta meta = item.getItemMeta();

        meta.setDisplayName("§6Instructions");

        List<String> lore = new ArrayList<>();
        lore.add("§7§m-------------------");
        lore.add("§eClic gauche: §cAcheter l'item");
        lore.add("§eClic droit: §aVendre l'item");
        lore.add("§7§m-------------------");

        meta.setLore(lore);
        item.setItemMeta(meta);
        return item;
    }
}
