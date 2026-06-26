package com.Lccc.minigame.game.tntrun;

import com.Lccc.minigame.game.GameBase;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;
import java.util.*;

public class TNTRunGame extends GameBase {

    private final Set<UUID> players = new HashSet<>();
    private final Set<UUID> readyPlayers = new HashSet<>();
    private final Set<UUID> alive = new HashSet<>();
    private final List<String> eliminatedOrder = new ArrayList<>();

    private BukkitTask startCountdownTask;
    private BukkitTask readyCountdownTask;

    private boolean gameStarted = false;
    private boolean blocksActive = false;
    private final Set<String> pendingRemove = new HashSet<>();

    private static final String BOSSBAR_ID = "tntrun_main";

    private final TNTRunListener listener;

    public TNTRunGame(JavaPlugin plugin) {
        super(plugin);
        this.listener = new TNTRunListener(this);
        plugin.getServer().getPluginManager().registerEvents(listener, plugin);
    }

    private void dispatch(String cmd) {
        Bukkit.dispatchCommand(Bukkit.getConsoleSender(), cmd);
    }

    @Override
    public void start() {
        running = true;
        gameStarted = false;
        blocksActive = false;
        pendingRemove.clear();
        players.clear();
        readyPlayers.clear();
        alive.clear();
        eliminatedOrder.clear();

        dispatch("bossbar add " + BOSSBAR_ID + " \"已准备 0/0 人\"");
        dispatch("bossbar set " + BOSSBAR_ID + " color green");
        dispatch("bossbar set " + BOSSBAR_ID + " max 1");

        for (Player p : Bukkit.getOnlinePlayers()) {
            addPlayer(p);
            p.setGameMode(GameMode.ADVENTURE);
            p.teleport(TNTRunConfig.LOBBY);
            p.getInventory().clear();
            giveReadyItem(p);
            dispatch("bossbar set " + BOSSBAR_ID + " players " + p.getName());
        }

        applyNightVision();
        updateBossBar("已准备 " + readyPlayers.size() + "/" + players.size() + " 人");
    }

    @Override
    public void end() {
        running = false;
        for (Player p : Bukkit.getOnlinePlayers()) {
            p.removePotionEffect(PotionEffectType.NIGHT_VISION);
        }
        if (startCountdownTask != null) startCountdownTask.cancel();
        if (readyCountdownTask != null) readyCountdownTask.cancel();
        dispatch("bossbar remove " + BOSSBAR_ID);
        players.clear();
        readyPlayers.clear();
        alive.clear();
        eliminatedOrder.clear();
        pendingRemove.clear();
    }

    @Override
    public void addPlayer(Player player) {
        players.add(player.getUniqueId());
    }

    @Override
    public void removePlayer(Player player) {
        players.remove(player.getUniqueId());
        readyPlayers.remove(player.getUniqueId());
        alive.remove(player.getUniqueId());
    }

    private void giveReadyItem(Player player) {
        ItemStack pearl = new ItemStack(Material.ENDER_PEARL);
        ItemMeta meta = pearl.getItemMeta();
        meta.displayName(Component.text("§a准备"));
        pearl.setItemMeta(meta);
        player.getInventory().setItem(0, pearl);
    }

    public void toggleReady(Player player) {
        if (gameStarted) return;
        if (!players.contains(player.getUniqueId())) return;
        UUID id = player.getUniqueId();
        if (readyPlayers.contains(id)) {
            readyPlayers.remove(id);
            ItemStack pearl = new ItemStack(Material.ENDER_PEARL);
            ItemMeta meta = pearl.getItemMeta();
            meta.displayName(Component.text("§a准备"));
            pearl.setItemMeta(meta);
            player.getInventory().setItem(0, pearl);
            if (readyCountdownTask != null) {
                readyCountdownTask.cancel();
                readyCountdownTask = null;
            }
        } else {
            readyPlayers.add(id);
            ItemStack eye = new ItemStack(Material.ENDER_EYE);
            ItemMeta meta = eye.getItemMeta();
            meta.displayName(Component.text("§c取消准备"));
            meta.setEnchantmentGlintOverride(true);
            eye.setItemMeta(meta);
            player.getInventory().setItem(0, eye);
            player.sendActionBar(Component.text("准备就绪", NamedTextColor.GREEN));
        }
        updateBossBar("已准备 " + readyPlayers.size() + "/" + players.size() + " 人");
        if (readyPlayers.size() == players.size() && players.size() > 0) {
            startReadyCountdown();
        }
    }

    private void updateBossBar(String title) {
        dispatch("bossbar set " + BOSSBAR_ID + " name \"" + title + "\"");
    }

    private void startReadyCountdown() {
        if (readyCountdownTask != null) readyCountdownTask.cancel();
        readyCountdownTask = new BukkitRunnable() {
            int count = TNTRunConfig.READY_COUNTDOWN;
            @Override
            public void run() {
                if (count <= 0) {
                    teleportToArena();
                    this.cancel();
                    return;
                }
                Bukkit.broadcast(Component.text("游戏将在 " + count + " 秒后开始！", NamedTextColor.YELLOW));
                count--;
            }
        }.runTaskTimer(plugin, 0L, 20L);
    }

    private void teleportToArena() {
        gameStarted = true;
        if (readyCountdownTask != null) readyCountdownTask.cancel();
        dispatch("bossbar remove " + BOSSBAR_ID);

        for (UUID id : players) {
            Player p = Bukkit.getPlayer(id);
            if (p != null) {
                p.getInventory().clear();
                alive.add(id);
                p.teleport(randomFirstLayerLocation());
                p.addPotionEffect(new PotionEffect(PotionEffectType.NIGHT_VISION, PotionEffect.INFINITE_DURATION, 0, false, false));
            }
        }

        dispatch("bossbar add " + BOSSBAR_ID + " \"游戏开始倒计时 " + TNTRunConfig.START_COUNTDOWN + " 秒\"");
        dispatch("bossbar set " + BOSSBAR_ID + " color green");
        dispatch("bossbar set " + BOSSBAR_ID + " max 1");
        for (Player p : Bukkit.getOnlinePlayers()) dispatch("bossbar set " + BOSSBAR_ID + " players " + p.getName());

        startCountdownTask = new BukkitRunnable() {
            int count = TNTRunConfig.START_COUNTDOWN;
            @Override
            public void run() {
                if (count <= 0) {
                    blocksActive = true;
                    updateBossBar("剩余玩家 " + alive.size() + " 人");
                    this.cancel();
                    return;
                }
                updateBossBar("游戏开始倒计时 " + count + " 秒");
                count--;
            }
        }.runTaskTimer(plugin, 0L, 20L);
    }

    private Location randomFirstLayerLocation() {
        int radius = TNTRunConfig.LAYERS[0][2];
        Random rand = new Random();
        double angle = rand.nextDouble() * 2 * Math.PI;
        int r = rand.nextInt(radius);
        int x = TNTRunConfig.CENTER_X + (int)(r * Math.cos(angle));
        int z = TNTRunConfig.CENTER_Z + (int)(r * Math.sin(angle));
        return new Location(Bukkit.getWorld("world"), x + 0.5, TNTRunConfig.LAYERS[0][0] + 0.5, z + 0.5);
    }

    public void handleBlockStep(Player player) {
        if (!blocksActive) return;
        if (!alive.contains(player.getUniqueId())) return;

        Location foot = player.getLocation().subtract(0, 0.1, 0);
        if (foot.getBlock().getType() != Material.SAND) return;

        int px = foot.getBlockX();
        int py = foot.getBlockY();
        int pz = foot.getBlockZ();

        String key = px + "," + py + "," + pz;
        if (pendingRemove.contains(key)) return;
        pendingRemove.add(key);

        Location sandLoc = new Location(player.getWorld(), px, py, pz);
        Location tntLoc = new Location(player.getWorld(), px, py - 1, pz);

        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            sandLoc.getBlock().setType(Material.AIR);
            tntLoc.getBlock().setType(Material.AIR);
            pendingRemove.remove(key);
        }, (long)(TNTRunConfig.DISAPPEAR_DELAY * 20));
    }

    public void eliminatePlayer(Player player) {
        if (!alive.contains(player.getUniqueId())) return;
        alive.remove(player.getUniqueId());
        eliminatedOrder.add(player.getName());
        player.setGameMode(GameMode.SPECTATOR);
        player.getInventory().clear();
        Bukkit.broadcast(Component.text(player.getName() + " 已淘汰", NamedTextColor.RED));
        updateBossBar("剩余玩家 " + alive.size() + " 人");
        if (alive.size() <= 1) endGame();
    }

    private void endGame() {
        blocksActive = false;
        dispatch("bossbar remove " + BOSSBAR_ID);

        String winner = "无";
        if (!alive.isEmpty()) {
            UUID winnerId = alive.iterator().next();
            Player p = Bukkit.getPlayer(winnerId);
            if (p != null) winner = p.getName();
        }

        List<String> rankings = new ArrayList<>();
        rankings.add(winner);
        List<String> reversed = new ArrayList<>(eliminatedOrder);
        Collections.reverse(reversed);
        rankings.addAll(reversed);

        Bukkit.broadcast(Component.text("=== TNT Run 排名 ===", NamedTextColor.GOLD));
        for (int i = 0; i < rankings.size(); i++) {
            NamedTextColor color = switch (i) {
                case 0 -> NamedTextColor.YELLOW;
                case 1 -> NamedTextColor.GRAY;
                case 2 -> NamedTextColor.GOLD;
                default -> NamedTextColor.WHITE;
            };
            Bukkit.broadcast(Component.text((i + 1) + ". " + rankings.get(i), color));
        }

        restoreArena();

        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            for (Player p : Bukkit.getOnlinePlayers()) {
                p.setGameMode(GameMode.ADVENTURE);
                p.teleport(TNTRunConfig.LOBBY);
                p.getInventory().clear();
                giveReadyItem(p);
            }
            readyPlayers.clear();
            alive.clear();
            eliminatedOrder.clear();
            pendingRemove.clear();
            gameStarted = false;
            blocksActive = false;
            dispatch("bossbar add " + BOSSBAR_ID + " \"已准备 0/" + players.size() + " 人\"");
            dispatch("bossbar set " + BOSSBAR_ID + " color green");
            dispatch("bossbar set " + BOSSBAR_ID + " max 1");
            for (Player p : Bukkit.getOnlinePlayers()) dispatch("bossbar set " + BOSSBAR_ID + " players " + p.getName());
        }, 20L * 3);
    }

    private void restoreArena() {
        World w = Bukkit.getWorld("world");
        int cx = TNTRunConfig.CENTER_X;
        int cz = TNTRunConfig.CENTER_Z;

        for (int[] layer : TNTRunConfig.LAYERS) {
            int sandY = layer[0], tntY = layer[1], radius = layer[2];
            double r2 = radius * radius;

            for (int x = cx - radius; x <= cx + radius; x++) {
                for (int z = cz - radius; z <= cz + radius; z++) {
                    if ((x - cx) * (x - cx) + (z - cz) * (z - cz) <= r2) {
                        w.getBlockAt(x, sandY, z).setType(Material.AIR);
                        w.getBlockAt(x, tntY, z).setType(Material.AIR);
                    }
                }
            }
        }

        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            for (int[] layer : TNTRunConfig.LAYERS) {
                int sandY = layer[0], tntY = layer[1], radius = layer[2];
                double r2 = radius * radius;

                for (int x = cx - radius; x <= cx + radius; x++) {
                    for (int z = cz - radius; z <= cz + radius; z++) {
                        if ((x - cx) * (x - cx) + (z - cz) * (z - cz) <= r2) {
                            w.getBlockAt(x, tntY, z).setType(Material.TNT);
                            w.getBlockAt(x, sandY, z).setType(Material.SAND);
                        }
                    }
                }
            }
        }, 10L);
    }

    public boolean isBlocksActive() { return blocksActive; }
    public boolean isInGame(Player player) { return players.contains(player.getUniqueId()); }
    public boolean isAlive(Player player) { return alive.contains(player.getUniqueId()); }
}