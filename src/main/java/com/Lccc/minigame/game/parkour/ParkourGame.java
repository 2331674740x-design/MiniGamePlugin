package com.Lccc.minigame.game.parkour;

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

public class ParkourGame extends GameBase {

    private final Set<UUID> players = new HashSet<>();
    private final Set<UUID> finished = new HashSet<>();
    private final Map<UUID, Integer> checkpoints = new HashMap<>();
    private final Map<UUID, Long> startTime = new HashMap<>();
    private final Map<UUID, Long> finishTime = new HashMap<>();
    private final List<UUID> rankings = new ArrayList<>();

    private boolean gameStarted = false;

    private static final String BOSSBAR_ID = "parkour_main";

    private final ParkourListener listener;

    public ParkourGame(JavaPlugin plugin) {
        super(plugin);
        this.listener = new ParkourListener(this);
        plugin.getServer().getPluginManager().registerEvents(listener, plugin);
    }

    private void dispatch(String cmd) { Bukkit.dispatchCommand(Bukkit.getConsoleSender(), cmd); }

    @Override
    public void start() {
        running = true; gameStarted = false;
        players.clear(); finished.clear(); checkpoints.clear(); startTime.clear(); finishTime.clear(); rankings.clear();

        dispatch("bossbar add " + BOSSBAR_ID + " \"跑酷准备就绪\"");
        dispatch("bossbar set " + BOSSBAR_ID + " color green");
        dispatch("bossbar set " + BOSSBAR_ID + " max 1");

        for (Player p : Bukkit.getOnlinePlayers()) {
            addPlayer(p); p.setGameMode(GameMode.ADVENTURE); p.teleport(ParkourConfig.LOBBY); p.getInventory().clear();
            dispatch("bossbar set " + BOSSBAR_ID + " players " + p.getName());
        }
        applyNightVision();
        Bukkit.broadcast(Component.text("跑酷准备就绪！踩下起点金块开始计时！", NamedTextColor.GOLD));
    }

    @Override
    public void end() {
        running = false;
        dispatch("bossbar remove " + BOSSBAR_ID);
        players.clear(); finished.clear(); checkpoints.clear(); startTime.clear(); finishTime.clear(); rankings.clear();
    }

    @Override public void addPlayer(Player p) { players.add(p.getUniqueId()); checkpoints.put(p.getUniqueId(), -1); }
    @Override public void removePlayer(Player p) { UUID id = p.getUniqueId(); players.remove(id); finished.remove(id); checkpoints.remove(id); startTime.remove(id); finishTime.remove(id); rankings.remove(id); }

    public void onStartBlock(Player p) {
        if (!players.contains(p.getUniqueId()) || startTime.containsKey(p.getUniqueId())) return;
        gameStarted = true; startTime.put(p.getUniqueId(), System.currentTimeMillis()); checkpoints.put(p.getUniqueId(), -1);
        p.getInventory().clear();
        ItemStack slime = new ItemStack(Material.SLIME_BALL); ItemMeta m = slime.getItemMeta(); m.displayName(Component.text("§a返回检查点")); slime.setItemMeta(m); p.getInventory().setItem(0, slime);
        p.sendMessage(Component.text("计时开始！", NamedTextColor.GREEN));
    }

    public void onCheckpoint(Player p, int index) {
        UUID id = p.getUniqueId(); if (!players.contains(id) || !startTime.containsKey(id) || finished.contains(id)) return;
        int cur = checkpoints.getOrDefault(id, -1); if (index <= cur) return;
        checkpoints.put(id, index);
        long elapsed = System.currentTimeMillis() - startTime.get(id);
        p.sendActionBar(Component.text("§e到达" + (index+1) + "号检查点：用时：" + elapsed/60000 + "分" + (elapsed%60000)/1000 + "秒"));
        p.playSound(p.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 1.0f, 1.0f);
    }

    public void onEndBlock(Player p) {
        UUID id = p.getUniqueId(); if (!players.contains(id) || !startTime.containsKey(id) || finished.contains(id)) return;
        finishTime.put(id, System.currentTimeMillis()); finished.add(id); rankings.add(id);
        long elapsed = finishTime.get(id) - startTime.get(id);
        Bukkit.broadcast(Component.text("§a" + p.getName() + " 完成跑酷！用时：" + elapsed/60000 + "分" + (elapsed%60000)/1000 + "秒（第" + rankings.size() + "名）"));
        p.sendMessage(Component.text("§6你的最终用时：" + String.format("%.2f", elapsed/1000.0) + "秒"));
    }

    public void onPlayerDeath(Player p) {
        UUID id = p.getUniqueId(); if (!players.contains(id) || !startTime.containsKey(id)) return;
        int cp = checkpoints.getOrDefault(id, -1);
        Location respawn = cp >= 0 ? ParkourConfig.CHECKPOINTS[cp] : ParkourConfig.START_BLOCKS[0];
        Bukkit.getScheduler().runTaskLater(plugin, () -> { p.spigot().respawn(); p.teleport(respawn); ItemStack slime = new ItemStack(Material.SLIME_BALL); ItemMeta m = slime.getItemMeta(); m.displayName(Component.text("§a返回检查点")); slime.setItemMeta(m); p.getInventory().setItem(0, slime); }, 1L);
    }

    public void returnToCheckpoint(Player p) {
        UUID id = p.getUniqueId(); if (!players.contains(id) || !startTime.containsKey(id)) return;
        int cp = checkpoints.getOrDefault(id, -1);
        p.teleport(cp >= 0 ? ParkourConfig.CHECKPOINTS[cp] : ParkourConfig.START_BLOCKS[0]);
        p.sendMessage(Component.text("§a已返回检查点"));
    }

    public boolean isStarted() { return gameStarted; }
    public boolean isInGame(Player p) { return players.contains(p.getUniqueId()); }
}