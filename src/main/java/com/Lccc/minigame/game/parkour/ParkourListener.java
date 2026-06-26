package com.Lccc.minigame.game.parkour;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.inventory.ItemStack;
import java.util.Random;

public class ParkourListener implements Listener {

    private final ParkourGame game;

    public ParkourListener(ParkourGame game) {
        this.game = game;
    }

    private boolean isIn2x2(Location loc, Location[] area) {
        for (Location l : area) {
            if (Math.abs(loc.getX() - l.getX()) < 1 && Math.abs(loc.getZ() - l.getZ()) < 1 && loc.getBlockY() == l.getBlockY()) {
                return true;
            }
        }
        return false;
    }

    @EventHandler
    public void onStep(PlayerMoveEvent event) {
        if (!game.isRunning()) return;
        Player player = event.getPlayer();
        if (!game.isInGame(player)) return;

        Location loc = event.getTo().getBlock().getLocation();
        int x = loc.getBlockX();
        int z = loc.getBlockZ();

        // 传送入口1
        if (x >= ParkourConfig.TELEPORT1_X1 && x <= ParkourConfig.TELEPORT1_X2 &&
                z >= ParkourConfig.TELEPORT1_Z1 && z <= ParkourConfig.TELEPORT1_Z2 &&
                loc.getBlockY() == ParkourConfig.TELEPORT1_Y) {
            player.teleport(ParkourConfig.TELEPORT1_DEST[new Random().nextInt(4)]);
            return;
        }

        // 传送入口2
        if (x >= ParkourConfig.TELEPORT2_X1 && x <= ParkourConfig.TELEPORT2_X2 &&
                z >= ParkourConfig.TELEPORT2_Z1 && z <= ParkourConfig.TELEPORT2_Z2 &&
                loc.getBlockY() == ParkourConfig.TELEPORT2_Y) {
            player.teleport(ParkourConfig.TELEPORT2_DEST[new Random().nextInt(4)]);
            return;
        }

        if (isIn2x2(loc, ParkourConfig.START_BLOCKS)) {
            game.onStartBlock(player);
            return;
        }
        if (isIn2x2(loc, ParkourConfig.END_BLOCKS)) {
            game.onEndBlock(player);
            return;
        }
        for (int i = 0; i < ParkourConfig.CHECKPOINTS.length; i++) {
            if (i == 14 || i == 15) {
                if (Math.abs(loc.getX() - ParkourConfig.CHECKPOINTS[i].getX()) < 1 &&
                        Math.abs(loc.getZ() - ParkourConfig.CHECKPOINTS[i].getZ()) < 1 &&
                        loc.getBlockY() == ParkourConfig.CHECKPOINTS[i].getBlockY()) {
                    game.onCheckpoint(player, 14);
                    return;
                }
                continue;
            }
            if (Math.abs(loc.getX() - ParkourConfig.CHECKPOINTS[i].getX()) < 1 &&
                    Math.abs(loc.getZ() - ParkourConfig.CHECKPOINTS[i].getZ()) < 1 &&
                    loc.getBlockY() == ParkourConfig.CHECKPOINTS[i].getBlockY()) {
                game.onCheckpoint(player, i);
                return;
            }
        }
    }

    @EventHandler
    public void onSlimeClick(PlayerInteractEvent event) {
        if (!game.isRunning()) return;
        if (event.getAction() != Action.RIGHT_CLICK_AIR && event.getAction() != Action.RIGHT_CLICK_BLOCK) return;

        Player player = event.getPlayer();
        ItemStack item = event.getItem();
        if (item == null || item.getType() != Material.SLIME_BALL) return;

        event.setCancelled(true);
        game.returnToCheckpoint(player);
    }

    @EventHandler
    public void onDeath(PlayerDeathEvent event) {
        if (!game.isRunning()) return;
        Player player = event.getPlayer();
        if (game.isInGame(player)) {
            event.getDrops().clear();
            game.onPlayerDeath(player);
        }
    }
}