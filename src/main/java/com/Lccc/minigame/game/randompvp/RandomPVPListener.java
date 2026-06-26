package com.Lccc.minigame.game.randompvp;

import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;

public class RandomPVPListener implements Listener {

    private final RandomPVPGame game;

    public RandomPVPListener(RandomPVPGame game) {
        this.game = game;
    }

    // 打开老虎机
    @EventHandler
    public void onSmokerClick(PlayerInteractEvent event) {
        if (!game.isRunning()) return;
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK) return;

        Block block = event.getClickedBlock();
        if (block == null || block.getType() != Material.SMOKER) return;

        event.setCancelled(true);
        game.openSlotMachine(event.getPlayer());
    }
    // 老虎机点击
    @EventHandler
    public void onSlotClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        if (!event.getView().getTitle().contains("装备老虎机")) return;
        event.setCancelled(true);

        ItemStack clicked = event.getCurrentItem();
        if (clicked == null) return;
        if (clicked.getType() == Material.GOLD_BLOCK) {
            game.startRolling(player);
        }
    }
}