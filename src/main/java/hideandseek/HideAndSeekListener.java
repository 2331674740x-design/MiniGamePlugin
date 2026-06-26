package com.Lccc.minigame.game.hideandseek;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.*;
import org.bukkit.entity.Arrow;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerToggleSneakEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;

import java.util.HashMap;
import java.util.Map;

public class HideAndSeekListener implements Listener {

    private final HideAndSeekGame game;
    private final Map<Player, Long> lastSneak = new HashMap<>();
    private final Map<Player, BukkitTask> sneakHoldTasks = new HashMap<>();

    public HideAndSeekListener(HideAndSeekGame game) {
        this.game = game;
    }

    @EventHandler
    public void onSneak(PlayerToggleSneakEvent event) {
        if (!game.isRunning()) return;
        Player player = event.getPlayer();
        if (!game.isHider(player)) return;

        if (event.isSneaking()) {
            long now = System.currentTimeMillis();
            Long last = lastSneak.get(player);

            if (last != null && (now - last) < 500) {
                if (sneakHoldTasks.containsKey(player)) {
                    sneakHoldTasks.get(player).cancel();
                    sneakHoldTasks.remove(player);
                }
                game.morph(player);
                lastSneak.remove(player);
                return;
            }
            lastSneak.put(player, now);

            if (!game.isFixed(player)) {
                BukkitTask task = new BukkitRunnable() {
                    @Override
                    public void run() {
                        if (player.isSneaking() && !game.isFixed(player) && game.isRunning()) {
                            game.setFixed(player);
                        }
                        sneakHoldTasks.remove(player);
                    }
                }.runTaskLater(JavaPlugin.getProvidingPlugin(HideAndSeekGame.class), 60L);
                sneakHoldTasks.put(player, task);
            }
        } else {
            if (sneakHoldTasks.containsKey(player)) {
                sneakHoldTasks.get(player).cancel();
                sneakHoldTasks.remove(player);
            }
        }
    }

    @EventHandler
    public void onMove(PlayerMoveEvent event) {
        if (!game.isRunning()) return;
        Player player = event.getPlayer();
        if (!game.isHider(player)) return;
        if (!game.isFixed(player)) return;

        if (event.getTo().getY() > event.getFrom().getY() && player.getVelocity().getY() > 0) {
            game.setUnfixed(player);
        }
    }

    @EventHandler
    public void onTaunt(PlayerInteractEvent event) {
        if (!game.isRunning()) return;
        if (event.getHand() != EquipmentSlot.HAND && event.getHand() != EquipmentSlot.OFF_HAND) return;
        if (event.getAction() != Action.RIGHT_CLICK_AIR && event.getAction() != Action.RIGHT_CLICK_BLOCK) return;

        Player player = event.getPlayer();
        if (!game.isHider(player)) return;
        ItemStack item = event.getItem();
        if (item == null || item.getType() != Material.FEATHER) return;

        event.setCancelled(true);
        game.taunt(player);
    }

    @EventHandler
    public void onEntityDamage(EntityDamageByEntityEvent event) {
        if (!game.isRunning()) return;
        if (!(event.getEntity() instanceof Player victim)) return;

        Player damager = getDamager(event);
        if (damager == null) return;

        if (game.isHunter(damager) && game.isHider(victim)) {
            event.setCancelled(false);
            victim.getWorld().spawnParticle(
                    Particle.BLOCK,
                    victim.getLocation().add(0, 1, 0),
                    20,
                    Material.RED_WOOL.createBlockData()
            );
            victim.getWorld().playSound(victim.getLocation(), Sound.BLOCK_STONE_BREAK, 1.0f, 1.0f);
        }
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent event) {
        if (!game.isRunning()) return;
        Player player = event.getPlayer();
        if (game.isHider(player) || game.isHunter(player)) {
            event.getDrops().clear();
            game.eliminatePlayer(player);
        }
    }

    private Player getDamager(EntityDamageByEntityEvent event) {
        if (event.getDamager() instanceof Player) return (Player) event.getDamager();
        if (event.getDamager() instanceof Arrow arrow && arrow.getShooter() instanceof Player shooter) return shooter;
        return null;
    }
}