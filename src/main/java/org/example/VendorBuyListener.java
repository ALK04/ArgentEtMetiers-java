package org.example;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.NamespacedKey;

public class VendorBuyListener implements Listener {

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        if (!"§6Marchand".equals(event.getView().getTitle())) return;

        event.setCancelled(true);

        ItemStack clicked = event.getCurrentItem();
        if (clicked == null || !clicked.hasItemMeta()) return;

        ItemMeta meta = clicked.getItemMeta();
        String itemKey = meta.getPersistentDataContainer().get(
                new NamespacedKey(ArgentEtMetiers.getInstance(), "vendor_item"),
                PersistentDataType.STRING
        );

        if (itemKey == null) return;

        PlayerData data = ArgentEtMetiers.getInstance().getPlayerData(player.getUniqueId());
        Material mat = clicked.getType();

        int buyPrice = ArgentEtMetiers.getInstance().getBuyPrice(itemKey);
        int sellPrice = ArgentEtMetiers.getInstance().getSellPrice(itemKey);

        if (event.isLeftClick()) {
            buy(player, data, mat, buyPrice);
        } else if (event.isRightClick()) {
            sell(player, data, mat, sellPrice);
        }
    }

    private void buy(Player player, PlayerData data, Material mat, int price) {
        if (data.getBalance() >= price) {
            data.removeBalance(price);
            player.getInventory().addItem(new ItemStack(mat, 64));
            player.sendMessage("§aVous avez acheté 64 " + mat.name() + " pour " + price + "⛃ !");
        } else {
            player.sendMessage("§cPas assez d'argent !");
        }
    }

    private void sell(Player player, PlayerData data, Material mat, int price) {
        if (player.getInventory().containsAtLeast(new ItemStack(mat), 64)) {
            player.getInventory().removeItem(new ItemStack(mat, 64));
            data.addBalance(price);
            player.sendMessage("§aVous avez vendu 64 " + mat.name() + " pour " + price + "⛃ !");
        } else {
            player.sendMessage("§cPas assez d'items !");
        }
    }
}

