package com.Lccc.minigame.game.onehit;

import org.bukkit.Material;
import org.bukkit.entity.Arrow;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.entity.ProjectileHitEvent;
import org.bukkit.event.entity.ProjectileLaunchEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;

public class OneHitListener implements Listener {

    private final OneHitGame game;

    public OneHitListener(OneHitGame game) {
        this.game = game;
    }

    @EventHandler
    public void onReadyClick(PlayerInteractEvent event) {
        if (!game.isRunning() || game.isStarted()) return;
        if (event.getAction() != Action.RIGHT_CLICK_AIR && event.getAction() != Action.RIGHT_CLICK_BLOCK) return;

        Player player = event.getPlayer();
        ItemStack item = event.getItem();
        if (item == null || !item.hasItemMeta()) return;
        String name = item.getItemMeta().getDisplayName();
        if (name.contains("准备") || name.contains("取消准备")) {
            event.setCancelled(true);
            game.toggleReady(player);
        }
    }

    @EventHandler
    public void onShoot(ProjectileLaunchEvent event) {
        if (!game.isRunning() || !game.isStarted()) return;
        if (!(event.getEntity() instanceof Arrow arrow)) return;
        if (!(arrow.getShooter() instanceof Player player)) return;
        if (!game.isAlive(player)) return;
        game.onPlayerShoot(player);
    }

    @EventHandler
    public void onArrowHit(ProjectileHitEvent event) {
        if (!game.isRunning() || !game.isStarted()) return;
        if (!(event.getEntity() instanceof Arrow arrow)) return;
        if (!(event.getHitEntity() instanceof Player victim)) return;
        if (!(arrow.getShooter() instanceof Player shooter)) return;
        if (!game.isAlive(victim) || !game.isAlive(shooter)) return;
        game.onArrowHit(victim, shooter);
        arrow.remove();
    }

    @EventHandler
    public void onArrowMiss(ProjectileHitEvent event) {
        if (!game.isRunning() || !game.isStarted()) return;
        if (!(event.getEntity() instanceof Arrow arrow)) return;
        if (event.getHitEntity() != null) return;
        if (!(arrow.getShooter() instanceof Player player)) return;
        if (!game.isAlive(player)) return;
        game.onArrowMiss(player);
        arrow.remove();
    }

    @EventHandler
    public void onFallDamage(EntityDamageEvent event) {
        if (!game.isRunning() || !game.isStarted()) return;
        if (!(event.getEntity() instanceof Player player)) return;
        if (!game.isAlive(player)) return;
        if (event.getCause() == EntityDamageEvent.DamageCause.FALL) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent event) {
        if (!game.isRunning() || !game.isStarted()) return;
        Player player = event.getPlayer();
        if (game.isInGame(player)) {
            event.getDrops().clear();
            event.setDeathMessage(null);
            game.eliminatePlayer(player, player.getKiller());
        }
    }
}