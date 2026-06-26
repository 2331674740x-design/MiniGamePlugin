package com.Lccc.minigame.game.bedwars;

import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.*;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.*;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.*;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.Location;
import org.bukkit.Bukkit;
import java.util.Map;
import java.util.HashMap;

public class BedWarsListener implements Listener {

    private final BedWarsGame game;
    private final Map<Player, Long> lastClickTime = new HashMap<>();

    public BedWarsListener(BedWarsGame game) { this.game = game; }

    @EventHandler public void onBlockPlace(BlockPlaceEvent event) {
        if (!game.isRunning() || !game.isGameStarted()) return;
        if (event.getBlock().getType() == Material.TNT) {
            Location loc = event.getBlock().getLocation().add(0.5, 0, 0.5);
            Bukkit.getScheduler().runTaskLater(
                    org.bukkit.plugin.java.JavaPlugin.getProvidingPlugin(BedWarsGame.class),
                    () -> { event.getBlock().setType(Material.AIR); TNTPrimed tnt = loc.getWorld().spawn(loc, TNTPrimed.class); tnt.setFuseTicks(60); }, 1L);
            return;
        }
        game.addPlacedBlock(event.getBlock().getLocation());
    }

    @EventHandler public void onBlockBreak(BlockBreakEvent event) {
        if (!game.isRunning() || !game.isGameStarted()) return;
        Player player = event.getPlayer(); Block block = event.getBlock(); Material mat = block.getType();
        if (mat == Material.RED_BED || mat == Material.BLUE_BED) { if (!game.canBreak(player, block.getLocation())) { event.setCancelled(true); return; } game.onBedBreak(block.getLocation(), player); return; }
        if (!game.canBreak(player, block.getLocation())) event.setCancelled(true);
    }

    @EventHandler public void onExplosion(EntityExplodeEvent event) {
        if (!game.isRunning() || !game.isGameStarted()) return;
        event.blockList().removeIf(b -> { if (b.getType() == Material.GLASS) return true; return !game.isPlacedBlock(b.getLocation()); });
    }

    @EventHandler public void onFireballUse(PlayerInteractEvent event) {
        if (!game.isRunning() || !game.isGameStarted()) return;
        if (event.getAction() != Action.RIGHT_CLICK_AIR && event.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        Player player = event.getPlayer(); ItemStack item = event.getItem();
        if (item == null || item.getType() != Material.FIRE_CHARGE) return;
        event.setCancelled(true);
        if (item.getAmount() > 1) item.setAmount(item.getAmount() - 1); else player.getInventory().setItem(event.getHand(), null);
        LargeFireball fireball = player.launchProjectile(LargeFireball.class);
        fireball.setVelocity(player.getLocation().getDirection().multiply(1.0));
        fireball.setIsIncendiary(false); fireball.setYield(3.0f);
    }

    @EventHandler public void onMove(PlayerMoveEvent event) {
        if (!game.isRunning() || !game.isGameStarted()) return;
        Player player = event.getPlayer();
        if (player.getLocation().getY() < BedWarsConfig.VOID_Y) game.onPlayerDeath(player, player.getKiller());
    }

    @EventHandler public void onDamage(EntityDamageEvent event) {
        if (!game.isRunning() || !game.isGameStarted()) return;
        if (!(event.getEntity() instanceof Player player)) return;
        if (player.getHealth() - event.getFinalDamage() > 0) return;

        event.setCancelled(true);
        player.setHealth(20);
        Player killer = null;
        if (event instanceof EntityDamageByEntityEvent e) {
            if (e.getDamager() instanceof Player k) killer = k;
            else if (e.getDamager() instanceof Arrow a && a.getShooter() instanceof Player k) killer = k;
            else if (e.getDamager() instanceof Fireball f && f.getShooter() instanceof Player k) killer = k;
        }
        game.onPlayerDeath(player, killer);
    }

    @EventHandler public void onPlayerKill(EntityDamageByEntityEvent event) {
        if (!game.isRunning() || !game.isGameStarted()) return;
        if (!(event.getEntity() instanceof Player victim)) return;
        if (victim.getHealth() - event.getFinalDamage() > 0) return;
        Player killer = null;
        if (event.getDamager() instanceof Player k) killer = k;
        else if (event.getDamager() instanceof Arrow a && a.getShooter() instanceof Player k) killer = k;
        else if (event.getDamager() instanceof Fireball f && f.getShooter() instanceof Player k) killer = k;
        if (killer == null) return;
        if (game.getTeam(victim) == game.getTeam(killer)) return;
        event.setCancelled(true);
        victim.setHealth(20);
        game.onPlayerDeath(victim, killer);
    }

    @EventHandler public void onEntityDamage(EntityDamageByEntityEvent event) {
        if (!game.isRunning() || !game.isGameStarted()) return;
        Player victim = null, damager = null;
        if (event.getEntity() instanceof Player v) victim = v;
        if (event.getDamager() instanceof Player d) damager = d;
        else if (event.getDamager() instanceof Arrow a && a.getShooter() instanceof Player s) damager = s;
        else if (event.getDamager() instanceof Fireball f && f.getShooter() instanceof Player s) damager = s;
        if (victim == null || damager == null) return;
        if (game.getTeam(victim) == game.getTeam(damager)) event.setCancelled(true);
    }

    @EventHandler public void onReadyClick(PlayerInteractEvent event) {
        if (game.isGameStarted()) return;
        if (event.getAction() != Action.RIGHT_CLICK_AIR && event.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        Player player = event.getPlayer(); ItemStack item = event.getItem();
        if (item == null || !item.hasItemMeta()) return;
        String name = item.getItemMeta().getDisplayName();
        if (name.contains("准备") || name.contains("取消准备")) { event.setCancelled(true); game.toggleReady(player); }
    }

    @EventHandler public void onTeamSelectItem(PlayerInteractEvent event) {
        if (game.isGameStarted()) return;
        if (event.getAction() != Action.RIGHT_CLICK_AIR && event.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        Player player = event.getPlayer(); ItemStack item = event.getItem();
        if (item == null || !item.hasItemMeta()) return;
        String name = item.getItemMeta().getDisplayName();
        if (name.contains("选择队伍") || name.contains("红队") || name.contains("蓝队")) { event.setCancelled(true); game.openTeamSelect(player); }
    }

    @EventHandler public void onTeamSelectGUI(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        if (!event.getView().title().toString().contains("选择队伍")) return;
        event.setCancelled(true);
        ItemStack clicked = event.getCurrentItem(); if (clicked == null || !clicked.hasItemMeta()) return;
        String name = clicked.getItemMeta().getDisplayName();
        if (name.contains("红队")) game.selectTeam(player, BedWarsGame.Team.RED);
        else if (name.contains("蓝队")) game.selectTeam(player, BedWarsGame.Team.BLUE);
    }

    @EventHandler public void onNpcClick(PlayerInteractEntityEvent event) {
        if (!game.isRunning() || !game.isGameStarted()) return;
        if (!(event.getRightClicked() instanceof Villager)) return;
        Player player = event.getPlayer(); if (game.getTeam(player) == null) return;
        org.bukkit.Location loc = event.getRightClicked().getLocation();
        if (loc.distance(BedWarsConfig.RED_SHOP) < 3) { event.setCancelled(true); game.getShop().openShop(player, false); }
        else if (loc.distance(BedWarsConfig.BLUE_SHOP) < 3) { event.setCancelled(true); game.getShop().openShop(player, false); }
        else if (loc.distance(BedWarsConfig.RED_UPGRADE_SHOP) < 3) { event.setCancelled(true); game.getShop().openShop(player, true); }
        else if (loc.distance(BedWarsConfig.BLUE_UPGRADE_SHOP) < 3) { event.setCancelled(true); game.getShop().openShop(player, true); }
    }

    @EventHandler public void onShopClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;
        String title = event.getView().title().toString(); if (!title.contains("物品商店") && !title.contains("团队增益商店")) return;
        event.setCancelled(true);
        ItemStack clicked = event.getCurrentItem(); if (clicked == null || !clicked.hasItemMeta()) return;
        ItemMeta meta = clicked.getItemMeta(); String name = meta.getDisplayName();
        boolean isUpgrade = title.contains("团队增益商店");
        if (name.contains("锋利")) { game.getShop().handlePurchase(player, "sharpness"); game.getShop().openShop(player, true); return; }
        if (name.contains("盔甲强化")) { game.getShop().handlePurchase(player, "protection"); game.getShop().openShop(player, true); return; }
        if (name.contains("急迫")) { game.getShop().handlePurchase(player, "haste"); game.getShop().openShop(player, true); return; }
        if (name.contains("摔落")) { game.getShop().handlePurchase(player, "slow_falling"); game.getShop().openShop(player, true); return; }
        if (name.contains("资源加速")) { game.getShop().handlePurchase(player, "resource"); game.getShop().openShop(player, true); return; }

        if (meta.hasLore() && !meta.lore().isEmpty()) {
            Long last = lastClickTime.get(player); long now = System.currentTimeMillis();
            if (last != null && now - last < 500) return;
            lastClickTime.put(player, now);
            handlePurchase(player, name);
            boolean finalIsUpgrade = isUpgrade;
            Bukkit.getScheduler().runTaskLater(
                    org.bukkit.plugin.java.JavaPlugin.getProvidingPlugin(BedWarsGame.class),
                    () -> game.getShop().openShop(player, finalIsUpgrade, "quick"),
                    1L
            );
            return;
        }

        if (name.contains("快速购买")) game.getShop().openShop(player, false, "quick");
        else if (name.contains("方块") && !name.contains("玻璃")) game.getShop().openShop(player, false, "blocks");
        else if (name.contains("武器")) game.getShop().openShop(player, false, "weapons");
        else if (name.contains("盔甲")) game.getShop().openShop(player, false, "armor");
        else if (name.contains("工具")) game.getShop().openShop(player, false, "tools");
        else if (name.contains("远程")) game.getShop().openShop(player, false, "ranged");
        else if (name.contains("药水")) game.getShop().openShop(player, false, "potions");
        else if (name.contains("道具")) game.getShop().openShop(player, false, "items");
    }

    private void handlePurchase(Player player, String name) {
        if (name.contains("羊毛")) game.getShop().handlePurchase(player, "wool16");
        else if (name.contains("金苹果")) game.getShop().handlePurchase(player, "golden_apple");
        else if (name.contains("石剑")) game.getShop().handlePurchase(player, "stone_sword");
        else if (name.contains("铁剑")) game.getShop().handlePurchase(player, "iron_sword");
        else if (name.contains("钻剑")) game.getShop().handlePurchase(player, "diamond_sword");
        else if (name.contains("锁链盔甲")) game.getShop().handlePurchase(player, "armor_chain");
        else if (name.contains("铁锭胸甲")) game.getShop().handlePurchase(player, "armor_iron");
        else if (name.contains("钻石胸甲")) game.getShop().handlePurchase(player, "armor_diamond");
        else if (name.contains("剪刀")) game.getShop().handlePurchase(player, "shears");
        else if (name.contains("木镐")) game.getShop().handlePurchase(player, "pick_wood");
        else if (name.contains("石镐")) game.getShop().handlePurchase(player, "pick_stone");
        else if (name.contains("铁镐")) game.getShop().handlePurchase(player, "pick_iron");
        else if (name.contains("钻镐")) game.getShop().handlePurchase(player, "pick_diamond");
        else if (name.contains("木斧")) game.getShop().handlePurchase(player, "axe_wood");
        else if (name.contains("石斧")) game.getShop().handlePurchase(player, "axe_stone");
        else if (name.contains("铁斧")) game.getShop().handlePurchase(player, "axe_iron");
        else if (name.contains("钻斧")) game.getShop().handlePurchase(player, "axe_diamond");
        else if (name.contains("弓") && name.contains("力量") && name.contains("冲击")) game.getShop().handlePurchase(player, "bow_power_punch");
        else if (name.contains("弓") && name.contains("力量")) game.getShop().handlePurchase(player, "bow_power1");
        else if (name.contains("弓")) game.getShop().handlePurchase(player, "bow");
        else if (name.contains("箭")) game.getShop().handlePurchase(player, "arrow6");
        else if (name.contains("跳跃")) game.getShop().handlePurchase(player, "potion_jump");
        else if (name.contains("速度")) game.getShop().handlePurchase(player, "potion_speed");
        else if (name.contains("隐身")) game.getShop().handlePurchase(player, "potion_invis");
        else if (name.contains("火焰弹")) game.getShop().handlePurchase(player, "fireball");
        else if (name.contains("TNT")) game.getShop().handlePurchase(player, "tnt");
        else if (name.contains("末影珍珠")) game.getShop().handlePurchase(player, "ender_pearl");
        else if (name.contains("水桶")) game.getShop().handlePurchase(player, "water_bucket");
        else if (name.contains("木板")) game.getShop().handlePurchase(player, "planks16");
        else if (name.contains("末地石")) game.getShop().handlePurchase(player, "endstone12");
        else if (name.contains("梯子")) game.getShop().handlePurchase(player, "ladder16");
        else if (name.contains("玻璃")) game.getShop().handlePurchase(player, "glass4");
        else if (name.contains("黑曜石")) game.getShop().handlePurchase(player, "obsidian4");
    }
}