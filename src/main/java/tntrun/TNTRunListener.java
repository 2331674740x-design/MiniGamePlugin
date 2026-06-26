package com.Lccc.minigame.game.tntrun;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.inventory.ItemStack;

public class TNTRunListener implements Listener {

    private final TNTRunGame game;

    public TNTRunListener(TNTRunGame game) {
        this.game = game;
    }

    @EventHandler
    public void onReadyClick(PlayerInteractEvent event) {
        if (!game.isRunning()) return;
        if (event.getAction() != Action.RIGHT_CLICK_AIR && event.getAction() != Action.RIGHT_CLICK_BLOCK) return;

        Player player = event.getPlayer();
        ItemStack item = event.getItem();
        if (item == null) return;

        if (item.getType() == Material.ENDER_PEARL || item.getType() == Material.ENDER_EYE) {
            event.setCancelled(true);
            game.toggleReady(player);
        }
    }

    @EventHandler
    public void onMove(PlayerMoveEvent event) {
        if (!game.isRunning()) return;
        Player player = event.getPlayer();
        if (!game.isAlive(player)) return;

        if (player.getLocation().getY() < TNTRunConfig.ELIMINATION_Y) {
            game.eliminatePlayer(player);
            return;
        }

        game.handleBlockStep(player);
    }

    @EventHandler
    public void onVoidDamage(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        if (!game.isInGame(player)) return;

        if (event.getCause() == EntityDamageEvent.DamageCause.VOID) {
            event.setCancelled(true);
            game.eliminatePlayer(player);
        }
    }

    @EventHandler
    public void onFallDamage(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        if (!game.isInGame(player)) return;
        if (event.getCause() == EntityDamageEvent.DamageCause.FALL) {
            event.setCancelled(true);
        }
    }
}