package com.Lccc.minigame.game.onehit;

import com.Lccc.minigame.game.GameBase;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;

import java.util.*;

public class OneHitGame extends GameBase {

    private final Set<UUID> players = new HashSet<>();
    private final Set<UUID> readyPlayers = new HashSet<>();
    private final Set<UUID> alive = new HashSet<>();
    private final List<String> eliminatedOrder = new ArrayList<>();
    private final Map<UUID, Integer> killStreak = new HashMap<>();
    private final Map<UUID, Boolean> hasArrow = new HashMap<>();
    private final Map<UUID, Long> arrowCooldown = new HashMap<>();

    private BukkitTask readyCountdownTask;
    private BukkitTask startCountdownTask;
    private BukkitTask arrowSupplyTask;

    private boolean gameStarted = false;
    private boolean canShoot = false;

    private static final String BOSSBAR_ID = "onehit_main";

    private final OneHitListener listener;

    public OneHitGame(JavaPlugin plugin) {
        super(plugin);
        this.listener = new OneHitListener(this);
        plugin.getServer().getPluginManager().registerEvents(listener, plugin);
    }

    private void dispatch(String cmd) { Bukkit.dispatchCommand(Bukkit.getConsoleSender(), cmd); }

    @Override
    public void start() {
        running = true; gameStarted = false; canShoot = false;
        players.clear(); readyPlayers.clear(); alive.clear(); eliminatedOrder.clear();
        killStreak.clear(); hasArrow.clear(); arrowCooldown.clear();

        dispatch("bossbar add " + BOSSBAR_ID + " \"已准备 0/0 人\"");
        dispatch("bossbar set " + BOSSBAR_ID + " color green");
        dispatch("bossbar set " + BOSSBAR_ID + " max 1");

        for (Player p : Bukkit.getOnlinePlayers()) {
            addPlayer(p); p.setGameMode(GameMode.ADVENTURE); p.teleport(OneHitConfig.LOBBY); p.getInventory().clear();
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
        if (startCountdownTask != null) startCountdownTask.cancel();
        if (arrowSupplyTask != null) arrowSupplyTask.cancel();
        dispatch("bossbar remove " + BOSSBAR_ID);
        players.clear(); readyPlayers.clear(); alive.clear(); eliminatedOrder.clear();
        killStreak.clear(); hasArrow.clear(); arrowCooldown.clear();
    }

    @Override public void addPlayer(Player p) { players.add(p.getUniqueId()); }
    @Override public void removePlayer(Player p) { UUID id = p.getUniqueId(); players.remove(id); readyPlayers.remove(id); alive.remove(id); killStreak.remove(id); hasArrow.remove(id); arrowCooldown.remove(id); }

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
        readyCountdownTask = new BukkitRunnable() { int count = OneHitConfig.READY_COUNTDOWN;
            @Override public void run() { if (count <= 0) { teleportToArena(); cancel(); return; } Bukkit.broadcast(Component.text("游戏将在 " + count + " 秒后开始！", NamedTextColor.YELLOW)); count--; }
        }.runTaskTimer(plugin, 0L, 20L);
    }

    private void teleportToArena() {
        gameStarted = true; if (readyCountdownTask != null) readyCountdownTask.cancel(); dispatch("bossbar remove " + BOSSBAR_ID);
        Random rand = new Random(); List<Location> spawns = new ArrayList<>(Arrays.asList(OneHitConfig.SPAWNS)); Collections.shuffle(spawns);
        int i = 0;
        for (UUID id : players) { Player p = Bukkit.getPlayer(id); if (p != null) { p.getInventory().clear(); alive.add(id); p.teleport(spawns.get(i % spawns.size())); i++; } }

        dispatch("bossbar add " + BOSSBAR_ID + " \"距离获得弓箭还有 " + OneHitConfig.START_COUNTDOWN + " 秒\"");
        dispatch("bossbar set " + BOSSBAR_ID + " color white"); dispatch("bossbar set " + BOSSBAR_ID + " max 1");
        for (Player p : Bukkit.getOnlinePlayers()) dispatch("bossbar set " + BOSSBAR_ID + " players " + p.getName());

        startCountdownTask = new BukkitRunnable() { int count = OneHitConfig.START_COUNTDOWN;
            @Override public void run() {
                if (count <= 0) {
                    canShoot = true;
                    for (UUID id : alive) { Player p = Bukkit.getPlayer(id); if (p != null) { ItemStack bow = new ItemStack(Material.BOW); ItemMeta m = bow.getItemMeta(); m.displayName(Component.text("§c一发入魂")); bow.setItemMeta(m); p.getInventory().addItem(bow); p.getInventory().addItem(new ItemStack(Material.ARROW)); hasArrow.put(id, true); p.sendActionBar(Component.text("§a箭矢已就绪！")); } }
                    updateBossBar("剩余玩家 " + alive.size() + " 人");
                    Bukkit.broadcast(Component.text("决斗开始！你是猎人，还是猎物？", NamedTextColor.GOLD));
                    startArrowSupply(); this.cancel(); return;
                }
                updateBossBar("距离获得弓箭还有 " + count + " 秒"); count--;
            }
        }.runTaskTimer(plugin, 0L, 20L);
    }

    private void startArrowSupply() {
        arrowSupplyTask = new BukkitRunnable() { long now;
            @Override public void run() { now = System.currentTimeMillis(); for (UUID id : alive) { Player p = Bukkit.getPlayer(id); if (p != null && p.getGameMode() != GameMode.SPECTATOR) { Long cd = arrowCooldown.get(id); if (cd != null && now >= cd) { p.getInventory().addItem(new ItemStack(Material.ARROW)); arrowCooldown.remove(id); hasArrow.put(id, true); p.sendActionBar(Component.text("§a箭矢已就绪！")); } else if (cd != null) { long rem = (cd - now)/1000; p.sendActionBar(Component.text("§c箭冷却: " + rem + " 秒")); } } } }
        }.runTaskTimer(plugin, 20L, 20L);
    }

    public void onPlayerShoot(Player p) { if (alive.contains(p.getUniqueId())) hasArrow.put(p.getUniqueId(), false); }

    public void onArrowHit(Player victim, Player shooter) {
        if (!alive.contains(victim.getUniqueId()) || !alive.contains(shooter.getUniqueId())) return;
        eliminatePlayer(victim, shooter);
        shooter.getInventory().addItem(new ItemStack(Material.ARROW)); hasArrow.put(shooter.getUniqueId(), true); arrowCooldown.remove(shooter.getUniqueId());
        shooter.sendActionBar(Component.text("§a好箭，兄弟好箭"));
    }

    public void onArrowMiss(Player p) { if (alive.contains(p.getUniqueId())) { p.sendActionBar(Component.text("§e哎呀，没射中呢")); arrowCooldown.put(p.getUniqueId(), System.currentTimeMillis() + OneHitConfig.ARROW_COOLDOWN * 1000L); } }

    public void eliminatePlayer(Player player, Player killer) {
        UUID id = player.getUniqueId(); if (!alive.contains(id)) return;
        alive.remove(id); eliminatedOrder.add(player.getName()); killStreak.remove(id); hasArrow.remove(id); arrowCooldown.remove(id);
        player.setGameMode(GameMode.SPECTATOR); player.getInventory().clear();
        if (killer != null) {
            Bukkit.broadcast(Component.text(killer.getName() + " 一箭射穿了 " + player.getName() + " 的要害！", NamedTextColor.RED));
            int streak = killStreak.merge(killer.getUniqueId(), 1, Integer::sum);
            if (streak == 2) Bukkit.broadcast(Component.text(killer.getName() + " 简直就是s1mple！", NamedTextColor.GOLD));
            else if (streak == 3) Bukkit.broadcast(Component.text("m0NESY附身" + killer.getName() + "?!", NamedTextColor.GOLD));
            else if (streak == 4) Bukkit.broadcast(Component.text("zywoo都不能阻止" + killer.getName() + "！", NamedTextColor.GOLD));
        } else Bukkit.broadcast(Component.text(player.getName() + " 被淘汰！", NamedTextColor.GRAY));
        updateBossBar("剩余玩家 " + alive.size() + " 人");
        if (alive.size() <= 1) endGame();
    }

    private void endGame() {
        canShoot = false; dispatch("bossbar remove " + BOSSBAR_ID); if (arrowSupplyTask != null) arrowSupplyTask.cancel();
        String winner = alive.isEmpty() ? "无" : Bukkit.getPlayer(alive.iterator().next()).getName();
        List<String> rankings = new ArrayList<>(); if (!alive.isEmpty()) rankings.add(winner);
        List<String> rev = new ArrayList<>(eliminatedOrder); Collections.reverse(rev); rankings.addAll(rev);
        Bukkit.broadcast(Component.text("=== 一发入魂 排名 ===", NamedTextColor.GOLD));
        for (int i = 0; i < rankings.size(); i++) { NamedTextColor c = switch(i){case 0->NamedTextColor.YELLOW;case 1->NamedTextColor.GRAY;case 2->NamedTextColor.GOLD;default->NamedTextColor.WHITE;}; Bukkit.broadcast(Component.text((i+1)+". "+rankings.get(i), c)); }
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            for (Player p : Bukkit.getOnlinePlayers()) { p.setGameMode(GameMode.ADVENTURE); p.getInventory().clear(); p.teleport(OneHitConfig.LOBBY); giveReadyItem(p); }
            readyPlayers.clear(); alive.clear(); eliminatedOrder.clear(); killStreak.clear(); hasArrow.clear(); arrowCooldown.clear(); gameStarted = false; canShoot = false;
            dispatch("bossbar add " + BOSSBAR_ID + " \"已准备 0/" + players.size() + " 人\"");
            dispatch("bossbar set " + BOSSBAR_ID + " color green"); dispatch("bossbar set " + BOSSBAR_ID + " max 1");
            for (Player p : Bukkit.getOnlinePlayers()) dispatch("bossbar set " + BOSSBAR_ID + " players " + p.getName());
        }, 20L * 3);
    }

    public boolean isInGame(Player p) { return players.contains(p.getUniqueId()); }
    public boolean isAlive(Player p) { return alive.contains(p.getUniqueId()); }
    public boolean isStarted() { return gameStarted; }
}