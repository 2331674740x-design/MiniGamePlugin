package com.Lccc.minigame.game.firestick;

import com.Lccc.minigame.game.GameBase;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.*;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;

import java.util.*;

public class FireStickGame extends GameBase {

    private final Set<UUID> players = new HashSet<>();
    private final Set<UUID> readyPlayers = new HashSet<>();
    private final Set<UUID> alive = new HashSet<>();
    private final List<String> eliminatedOrder = new ArrayList<>();
    private final Map<UUID, Long> doubleJumpCooldown = new HashMap<>();

    private BukkitTask readyCountdownTask;
    private boolean gameStarted = false;

    private static final String BOSSBAR_ID = "firestick_main";

    private final FireStickListener listener;

    public FireStickGame(JavaPlugin plugin) {
        super(plugin);
        this.listener = new FireStickListener(this);
        plugin.getServer().getPluginManager().registerEvents(listener, plugin);
    }

    private void dispatch(String cmd) { Bukkit.dispatchCommand(Bukkit.getConsoleSender(), cmd); }

    @Override
    public void start() {
        running = true; gameStarted = false;
        players.clear(); readyPlayers.clear(); alive.clear(); eliminatedOrder.clear(); doubleJumpCooldown.clear();

        dispatch("bossbar add " + BOSSBAR_ID + " \"已准备 0/0 人\"");
        dispatch("bossbar set " + BOSSBAR_ID + " color green");
        dispatch("bossbar set " + BOSSBAR_ID + " max 1");

        for (Player p : Bukkit.getOnlinePlayers()) {
            addPlayer(p);
            p.setGameMode(GameMode.ADVENTURE); p.teleport(FireStickConfig.LOBBY); p.getInventory().clear();
            giveReadyItem(p);
            dispatch("bossbar set " + BOSSBAR_ID + " players " + p.getName());
        }
        applyNightVision();
        updateBossBar("已准备 " + readyPlayers.size() + "/" + players.size() + " 人");
    }

    @Override
    public void end() {
        running = false;
        if (readyCountdownTask != null) readyCountdownTask.cancel();
        dispatch("bossbar remove " + BOSSBAR_ID);
        players.clear(); readyPlayers.clear(); alive.clear(); eliminatedOrder.clear(); doubleJumpCooldown.clear();
    }

    @Override public void addPlayer(Player p) { players.add(p.getUniqueId()); }
    @Override public void removePlayer(Player p) { UUID id = p.getUniqueId(); players.remove(id); readyPlayers.remove(id); alive.remove(id); doubleJumpCooldown.remove(id); }

    private void giveReadyItem(Player p) { ItemStack pearl = new ItemStack(Material.ENDER_PEARL); ItemMeta m = pearl.getItemMeta(); m.displayName(Component.text("§a准备")); pearl.setItemMeta(m); p.getInventory().setItem(0, pearl); }

    public void toggleReady(Player p) {
        if (gameStarted || !players.contains(p.getUniqueId())) return;
        UUID id = p.getUniqueId();
        if (readyPlayers.contains(id)) { readyPlayers.remove(id); p.getInventory().setItem(0, new ItemStack(Material.ENDER_PEARL)); if (readyCountdownTask != null) { readyCountdownTask.cancel(); readyCountdownTask = null; } }
        else { readyPlayers.add(id); ItemStack eye = new ItemStack(Material.ENDER_EYE); ItemMeta m = eye.getItemMeta(); m.displayName(Component.text("§c取消准备")); m.setEnchantmentGlintOverride(true); eye.setItemMeta(m); p.getInventory().setItem(0, eye); p.sendActionBar(Component.text("准备就绪", NamedTextColor.GREEN)); }
        updateBossBar("已准备 " + readyPlayers.size() + "/" + players.size() + " 人");
        if (readyPlayers.size() == players.size() && !readyPlayers.isEmpty()) startReadyCountdown();
    }

    private void updateBossBar(String title) { dispatch("bossbar set " + BOSSBAR_ID + " name \"" + title + "\""); }

    private void startReadyCountdown() {
        if (readyCountdownTask != null) readyCountdownTask.cancel();
        readyCountdownTask = new BukkitRunnable() { int count = FireStickConfig.READY_COUNTDOWN;
            @Override public void run() { if (count <= 0) { startGame(); cancel(); return; } Bukkit.broadcast(Component.text("游戏将在 " + count + " 秒后开始！", NamedTextColor.YELLOW)); count--; }
        }.runTaskTimer(plugin, 0L, 20L);
    }

    private void startGame() {
        gameStarted = true; dispatch("bossbar remove " + BOSSBAR_ID);
        for (UUID id : players) { Player p = Bukkit.getPlayer(id); if (p != null) { p.getInventory().clear(); alive.add(id); p.teleport(FireStickConfig.SPAWN); giveGear(p); p.addPotionEffect(new PotionEffect(PotionEffectType.SPEED, PotionEffect.INFINITE_DURATION, 1, false, false)); p.addPotionEffect(new PotionEffect(PotionEffectType.JUMP_BOOST, PotionEffect.INFINITE_DURATION, 1, false, false)); } }
        dispatch("bossbar add " + BOSSBAR_ID + " \"剩余玩家 " + alive.size() + " 人\"");
        dispatch("bossbar set " + BOSSBAR_ID + " color red"); dispatch("bossbar set " + BOSSBAR_ID + " max 1");
        for (Player p : Bukkit.getOnlinePlayers()) dispatch("bossbar set " + BOSSBAR_ID + " players " + p.getName());
        Bukkit.broadcast(Component.text("烧火棍开始！把对手打进虚空！", NamedTextColor.GOLD));
    }

    private void giveGear(Player p) {
        ItemStack stick = new ItemStack(Material.BLAZE_ROD); ItemMeta m = stick.getItemMeta(); m.displayName(Component.text("§c烧火棍")); m.addEnchant(Enchantment.KNOCKBACK, 2, true); stick.setItemMeta(m); p.getInventory().setItem(0, stick);
        ItemStack feather = new ItemStack(Material.FEATHER); ItemMeta fm = feather.getItemMeta(); fm.displayName(Component.text("§b二段跳")); feather.setItemMeta(fm); p.getInventory().setItemInOffHand(feather);
    }

    public void eliminatePlayer(Player player, Player killer) {
        UUID id = player.getUniqueId(); if (!alive.contains(id)) return;
        alive.remove(id); eliminatedOrder.add(player.getName());
        player.setGameMode(GameMode.SPECTATOR); player.getInventory().clear();
        if (killer != null) Bukkit.broadcast(Component.text(player.getName() + " 被 " + killer.getName() + " 送去月球基地了！", NamedTextColor.GOLD));
        else Bukkit.broadcast(Component.text(player.getName() + " 掉入了虚空！", NamedTextColor.GRAY));
        updateBossBar("剩余玩家 " + alive.size() + " 人");
        if (alive.size() <= 1) endGame();
    }

    private void endGame() {
        gameStarted = false; dispatch("bossbar remove " + BOSSBAR_ID);
        String winner = alive.isEmpty() ? "无" : Bukkit.getPlayer(alive.iterator().next()).getName();
        List<String> rankings = new ArrayList<>(); if (!alive.isEmpty()) rankings.add(winner);
        List<String> reversed = new ArrayList<>(eliminatedOrder); Collections.reverse(reversed); rankings.addAll(reversed);
        Bukkit.broadcast(Component.text("=== 烧火棍排名 ===", NamedTextColor.GOLD));
        for (int i = 0; i < rankings.size(); i++) { NamedTextColor color = switch(i){case 0->NamedTextColor.YELLOW;case 1->NamedTextColor.GRAY;case 2->NamedTextColor.GOLD;default->NamedTextColor.WHITE;}; Bukkit.broadcast(Component.text((i+1)+". "+rankings.get(i), color)); }
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            for (Player p : Bukkit.getOnlinePlayers()) { p.setGameMode(GameMode.ADVENTURE); p.getInventory().clear(); p.teleport(FireStickConfig.LOBBY); giveReadyItem(p); }
            readyPlayers.clear(); alive.clear(); eliminatedOrder.clear(); doubleJumpCooldown.clear(); gameStarted = false;
            dispatch("bossbar add " + BOSSBAR_ID + " \"已准备 0/" + players.size() + " 人\"");
            dispatch("bossbar set " + BOSSBAR_ID + " color green"); dispatch("bossbar set " + BOSSBAR_ID + " max 1");
            for (Player p : Bukkit.getOnlinePlayers()) dispatch("bossbar set " + BOSSBAR_ID + " players " + p.getName());
        }, 20L * 3);
    }

    public void handleVoid(Player p) { if (alive.contains(p.getUniqueId())) eliminatePlayer(p, p.getKiller()); }
    public boolean canDoubleJump(Player p) { UUID id = p.getUniqueId(); long now = System.currentTimeMillis(); Long last = doubleJumpCooldown.get(id); if (last != null && now - last < FireStickConfig.DOUBLE_JUMP_COOLDOWN * 1000L) return false; doubleJumpCooldown.put(id, now); return true; }
    public void showDoubleJumpStatus(Player p) { UUID id = p.getUniqueId(); long now = System.currentTimeMillis(); Long last = doubleJumpCooldown.get(id); if (last == null || now - last >= FireStickConfig.DOUBLE_JUMP_COOLDOWN * 1000L) p.sendActionBar(Component.text("§a二段跳 已准备就绪！")); else { long rem = FireStickConfig.DOUBLE_JUMP_COOLDOWN - (now - last)/1000; p.sendActionBar(Component.text("§c二段跳剩余冷却：" + rem + " 秒")); } }
    public boolean isInGame(Player p) { return players.contains(p.getUniqueId()); }
    public boolean isAlive(Player p) { return alive.contains(p.getUniqueId()); }
    public boolean isStarted() { return gameStarted; }
}