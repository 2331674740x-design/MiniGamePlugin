package com.Lccc.minigame.game.spleef;

import com.Lccc.minigame.game.GameBase;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.*;
import org.bukkit.block.data.BlockData;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;

import java.util.*;

public class SpleefGame extends GameBase {

    private final Set<UUID> players = new HashSet<>();
    private final Set<UUID> readyPlayers = new HashSet<>();
    private final Set<UUID> alive = new HashSet<>();
    private final List<String> eliminatedOrder = new ArrayList<>();
    private final Map<Location, BlockData> brokenBlocks = new HashMap<>();

    private BukkitTask startCountdownTask;
    private BukkitTask readyCountdownTask;

    private boolean gameStarted = false;
    private boolean canDig = false;

    private static final String BOSSBAR_ID = "spleef_main";

    private final SpleefListener listener;

    public SpleefGame(JavaPlugin plugin) {
        super(plugin);
        this.listener = new SpleefListener(this);
        plugin.getServer().getPluginManager().registerEvents(listener, plugin);
    }

    private void dispatch(String cmd) { Bukkit.dispatchCommand(Bukkit.getConsoleSender(), cmd); }

    @Override
    public void start() {
        running = true; gameStarted = false; canDig = false;
        players.clear(); readyPlayers.clear(); alive.clear(); eliminatedOrder.clear(); brokenBlocks.clear();

        dispatch("bossbar add " + BOSSBAR_ID + " \"已准备 0/0 人\"");
        dispatch("bossbar set " + BOSSBAR_ID + " color green");
        dispatch("bossbar set " + BOSSBAR_ID + " max 1");

        for (Player p : Bukkit.getOnlinePlayers()) {
            addPlayer(p); p.setGameMode(GameMode.ADVENTURE); p.teleport(SpleefConfig.LOBBY); p.getInventory().clear();
            giveReadyItem(p);
            dispatch("bossbar set " + BOSSBAR_ID + " players " + p.getName());
        }
        applyNightVision();
        updateBossBar("已准备 " + readyPlayers.size() + "/" + players.size() + " 人");
    }

    @Override
    public void end() {
        running = false;
        if (startCountdownTask != null) startCountdownTask.cancel();
        if (readyCountdownTask != null) readyCountdownTask.cancel();
        dispatch("bossbar remove " + BOSSBAR_ID);
        players.clear(); readyPlayers.clear(); alive.clear(); eliminatedOrder.clear(); brokenBlocks.clear();
    }

    @Override public void addPlayer(Player p) { players.add(p.getUniqueId()); }
    @Override public void removePlayer(Player p) { UUID id = p.getUniqueId(); players.remove(id); readyPlayers.remove(id); alive.remove(id); }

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
        readyCountdownTask = new BukkitRunnable() { int count = SpleefConfig.READY_COUNTDOWN;
            @Override public void run() { if (count <= 0) { teleportToArena(); cancel(); return; } Bukkit.broadcast(Component.text("游戏将在 " + count + " 秒后开始！", NamedTextColor.YELLOW)); count--; }
        }.runTaskTimer(plugin, 0L, 20L);
    }

    private void teleportToArena() {
        gameStarted = true; if (readyCountdownTask != null) readyCountdownTask.cancel(); dispatch("bossbar remove " + BOSSBAR_ID);
        for (UUID id : players) { Player p = Bukkit.getPlayer(id); if (p != null) { p.getInventory().clear(); alive.add(id); p.teleport(SpleefConfig.SPAWN); p.setGameMode(GameMode.SURVIVAL); giveGear(p); } }
        dispatch("bossbar add " + BOSSBAR_ID + " \"游戏开始倒计时 " + SpleefConfig.START_COUNTDOWN + " 秒\"");
        dispatch("bossbar set " + BOSSBAR_ID + " color white"); dispatch("bossbar set " + BOSSBAR_ID + " max 1");
        for (Player p : Bukkit.getOnlinePlayers()) dispatch("bossbar set " + BOSSBAR_ID + " players " + p.getName());
        startCountdownTask = new BukkitRunnable() { int count = SpleefConfig.START_COUNTDOWN;
            @Override public void run() { if (count <= 0) { canDig = true; updateBossBar("剩余玩家 " + alive.size() + " 人"); cancel(); return; } updateBossBar("游戏开始倒计时 " + count + " 秒"); count--; }
        }.runTaskTimer(plugin, 0L, 20L);
    }

    private void giveGear(Player p) { ItemStack shovel = new ItemStack(Material.DIAMOND_SHOVEL); ItemMeta m = shovel.getItemMeta(); m.displayName(Component.text("§b掘一死战铲")); m.addEnchant(Enchantment.EFFICIENCY, 5, true); shovel.setItemMeta(m); p.getInventory().setItem(0, shovel); }

    public void addBrokenBlock(Location loc, BlockData data) { brokenBlocks.put(loc.clone(), data.clone()); }
    public boolean canDig() { return canDig; }
    public boolean isInGame(Player p) { return players.contains(p.getUniqueId()); }
    public boolean isAlive(Player p) { return alive.contains(p.getUniqueId()); }
    public boolean isStarted() { return gameStarted; }

    public void addSnowball(Player p) { if (alive.contains(p.getUniqueId())) p.getInventory().addItem(new ItemStack(Material.SNOWBALL, 2)); }

    public void eliminatePlayer(Player p) {
        UUID id = p.getUniqueId(); if (!alive.contains(id)) return;
        alive.remove(id); eliminatedOrder.add(p.getName());
        p.setGameMode(GameMode.SPECTATOR); p.getInventory().clear();
        Bukkit.broadcast(Component.text(p.getName() + " 被淘汰！", NamedTextColor.RED));
        updateBossBar("剩余玩家 " + alive.size() + " 人");
        if (alive.size() <= 1) endGame();
    }

    private void restoreArena() { for (Map.Entry<Location, BlockData> e : brokenBlocks.entrySet()) e.getKey().getBlock().setBlockData(e.getValue(), false); brokenBlocks.clear(); }

    private void endGame() {
        canDig = false; dispatch("bossbar remove " + BOSSBAR_ID);
        String winner = alive.isEmpty() ? "无" : Bukkit.getPlayer(alive.iterator().next()).getName();
        List<String> rankings = new ArrayList<>(); if (!alive.isEmpty()) rankings.add(winner);
        List<String> rev = new ArrayList<>(eliminatedOrder); Collections.reverse(rev); rankings.addAll(rev);
        Bukkit.broadcast(Component.text("=== 掘一死战 排名 ===", NamedTextColor.GOLD));
        for (int i = 0; i < rankings.size(); i++) { NamedTextColor c = switch(i){case 0->NamedTextColor.YELLOW;case 1->NamedTextColor.GRAY;case 2->NamedTextColor.GOLD;default->NamedTextColor.WHITE;}; Bukkit.broadcast(Component.text((i+1)+". "+rankings.get(i), c)); }
        restoreArena();
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            for (Player p : Bukkit.getOnlinePlayers()) { p.setGameMode(GameMode.ADVENTURE); p.getInventory().clear(); p.teleport(SpleefConfig.LOBBY); giveReadyItem(p); }
            readyPlayers.clear(); alive.clear(); eliminatedOrder.clear(); gameStarted = false; canDig = false;
            dispatch("bossbar add " + BOSSBAR_ID + " \"已准备 0/" + players.size() + " 人\"");
            dispatch("bossbar set " + BOSSBAR_ID + " color green"); dispatch("bossbar set " + BOSSBAR_ID + " max 1");
            for (Player p : Bukkit.getOnlinePlayers()) dispatch("bossbar set " + BOSSBAR_ID + " players " + p.getName());
        }, 20L * 3);
    }

    public void checkMagma(Player p) { if (alive.contains(p.getUniqueId()) && p.getLocation().getBlock().getType() == Material.LAVA) eliminatePlayer(p); }
}