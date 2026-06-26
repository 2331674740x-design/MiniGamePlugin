package com.Lccc.minigame.game.firestick;

import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.Vector;
import org.bukkit.event.entity.EntityDamageEvent;

public class FireStickListener implements Listener {

    private final FireStickGame game;

    public FireStickListener(FireStickGame game) {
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
    public void onMove(PlayerMoveEvent event) {
        if (!game.isRunning() || !game.isStarted()) return;
        Player player = event.getPlayer();
        if (!game.isAlive(player)) return;

        if (player.getLocation().getY() < FireStickConfig.VOID_Y) {
            game.handleVoid(player);
        }
        game.showDoubleJumpStatus(player);
    }

    @EventHandler
    public void onFeatherClick(PlayerInteractEvent event) {
        if (!game.isRunning() || !game.isStarted()) return;
        if (event.getAction() != Action.RIGHT_CLICK_AIR && event.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        Player player = event.getPlayer();
        if (!game.isAlive(player)) return;

        ItemStack main = player.getInventory().getItemInMainHand();
        ItemStack off = player.getInventory().getItemInOffHand();
        boolean hasFeather = (main != null && main.getType() == Material.FEATHER) ||
                (off != null && off.getType() == Material.FEATHER);
        if (!hasFeather) return;

        event.setCancelled(true);
        if (game.canDoubleJump(player)) {
            Vector velocity = player.getVelocity();
            velocity.setY(FireStickConfig.DOUBLE_JUMP_HEIGHT / 2.5);
            player.setVelocity(velocity);
            player.playSound(player.getLocation(), Sound.ENTITY_BLAZE_SHOOT, 1.0f, 1.0f);
        }
        game.showDoubleJumpStatus(player);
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
    public void onDamage(EntityDamageByEntityEvent event) {
        if (!game.isRunning() || !game.isStarted()) return;
        if (!(event.getEntity() instanceof Player victim)) return;
        if (!(event.getDamager() instanceof Player attacker)) return;
        if (!game.isAlive(victim) || !game.isAlive(attacker)) return;

        Vector dir = victim.getLocation().toVector().subtract(attacker.getLocation().toVector()).normalize();
        dir.setY(0.4);
        victim.setVelocity(dir.multiply(FireStickConfig.KNOCKBACK_DISTANCE / 2.0));
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent event) {
        if (!game.isRunning() || !game.isStarted()) return;
        Player player = event.getPlayer();
        if (game.isInGame(player)) {
            event.getDrops().clear();
            event.setDeathMessage(null);
            Player killer = player.getKiller();
            game.eliminatePlayer(player, killer);
        }
    }
}