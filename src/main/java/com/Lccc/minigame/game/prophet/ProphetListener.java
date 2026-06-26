package com.Lccc.minigame.game.prophet;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;

public class ProphetListener implements Listener {

    private final ProphetGame game;

    public ProphetListener(ProphetGame game) {
        this.game = game;
    }

    // 准备道具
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

    // 开门检测（夜晚期间右键木门）
    @EventHandler
    public void onDoorOpen(PlayerInteractEvent event) {
        if (!game.isRunning() || !game.isStarted()) return;
        if (game.getPhase() != ProphetGame.Phase.NIGHT) return;
        if (event.getAction() != Action.RIGHT_CLICK_BLOCK) return;

        Material block = event.getClickedBlock() != null ? event.getClickedBlock().getType() : null;
        if (block == null) return;
        if (!block.name().contains("DOOR")) return;

        Player player = event.getPlayer();
        if (!game.isAlive(player)) return;

        // 全局广播
        for (Player p : player.getWorld().getPlayers()) {
            p.sendMessage(Component.text("有扇门被敲开了...", NamedTextColor.GRAY));
            p.playSound(p.getLocation(), Sound.BLOCK_WOODEN_DOOR_OPEN, 0.5f, 1.0f);
        }
    }
}