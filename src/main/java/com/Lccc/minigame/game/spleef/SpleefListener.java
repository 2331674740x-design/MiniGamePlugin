package com.Lccc.minigame.game.spleef;

import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.entity.Player;
import org.bukkit.entity.Snowball;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.ProjectileHitEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.inventory.ItemStack;

public class SpleefListener implements Listener {

    private final SpleefGame game;

    public SpleefListener(SpleefGame game) {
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
    public void onBlockBreak(BlockBreakEvent event) {
        if (!game.isRunning() || !game.isStarted()) return;
        if (!game.canDig()) { event.setCancelled(true); return; }

        Player player = event.getPlayer();
        if (!game.isAlive(player)) return;

        Block block = event.getBlock();
        if (block.getType() == Material.SNOW_BLOCK || block.getType() == Material.SNOW) {
            event.setDropItems(false);
            event.setCancelled(false);
            game.addSnowball(player);
            game.addBrokenBlock(block.getLocation(), block.getBlockData());
        } else {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onSnowballHit(ProjectileHitEvent event) {
        if (!game.isRunning() || !game.isStarted()) return;
        if (!(event.getEntity() instanceof Snowball)) return;
        if (!(event.getEntity().getShooter() instanceof Player)) return;

        Block block = event.getHitBlock();
        if (block != null && (block.getType() == Material.SNOW_BLOCK || block.getType() == Material.SNOW)) {
            BlockData originalData = block.getBlockData();
            block.setType(Material.AIR);
            block.getWorld().playSound(block.getLocation(), Sound.BLOCK_SNOW_BREAK, 1.0f, 1.0f);
            game.addBrokenBlock(block.getLocation(), originalData);
        }
    }

    @EventHandler
    public void onDamage(EntityDamageByEntityEvent event) {
        if (!game.isRunning() || !game.isStarted()) return;
        if (event.getEntity() instanceof Player && event.getDamager() instanceof Player) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onMove(PlayerMoveEvent event) {
        if (!game.isRunning() || !game.isStarted()) return;
        Player player = event.getPlayer();
        if (!game.isAlive(player)) return;
        game.checkMagma(player);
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
}