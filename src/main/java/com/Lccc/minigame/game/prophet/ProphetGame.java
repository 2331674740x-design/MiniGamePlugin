package com.Lccc.minigame.game.prophet;

import com.Lccc.minigame.game.GameBase;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.event.ClickEvent;
import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;

import java.util.*;

public class ProphetGame extends GameBase {

    public enum Role { PROPHET, BELIEVER, DOCTOR, HUNTER, VILLAGER, IDIOT }
    public enum Phase { READY, FIRST_NIGHT, DAY_DISCUSS, DAY_VOTE, NIGHT, END }

    private final Map<UUID, Role> roles = new HashMap<>();
    private final Map<UUID, Integer> roomNumber = new HashMap<>();
    private final Set<UUID> alive = new HashSet<>();
    private final Set<UUID> readyPlayers = new HashSet<>();
    private final Set<UUID> eliminated = new HashSet<>();
    private final List<String> eliminatedOrder = new ArrayList<>();

    private UUID prophetUUID, believerUUID, doctorUUID, hunterUUID;
    private boolean doctorUsed = false;
    private UUID cursedTarget = null;
    private UUID hunterTarget = null;
    private boolean firstDay = true;

    private Phase currentPhase = Phase.READY;
    private BukkitTask phaseTask;
    private static final String BOSSBAR_ID = "prophet_main";

    private final ProphetListener listener;

    public ProphetGame(JavaPlugin plugin) {
        super(plugin);
        this.listener = new ProphetListener(this);
        plugin.getServer().getPluginManager().registerEvents(listener, plugin);
    }

    @Override
    public void start() {
        running = true;
        roles.clear(); roomNumber.clear(); alive.clear(); readyPlayers.clear(); eliminated.clear(); eliminatedOrder.clear();
        prophetUUID = null; believerUUID = null; doctorUUID = null; hunterUUID = null;
        doctorUsed = false; cursedTarget = null; hunterTarget = null; firstDay = true;
        currentPhase = Phase.READY;

        // 创建原版BossBar
        dispatch("bossbar add " + BOSSBAR_ID + " \"准备中\"");
        dispatch("bossbar set " + BOSSBAR_ID + " color white");
        dispatch("bossbar set " + BOSSBAR_ID + " max 1");
        for (Player p : Bukkit.getOnlinePlayers()) {
            dispatch("bossbar set " + BOSSBAR_ID + " players " + p.getName());
        }

        for (Player p : Bukkit.getOnlinePlayers()) {
            p.setGameMode(GameMode.ADVENTURE);
            p.teleport(ProphetConfig.LOBBY);
            p.getInventory().clear();
            giveReadyItem(p);
        }
        applyNightVision();
        updateBossBar("已准备 " + readyPlayers.size() + "/" + Bukkit.getOnlinePlayers().size() + " 人", 0);
    }

    @Override
    public void end() {
        running = false;
        if (phaseTask != null) phaseTask.cancel();
        dispatch("bossbar remove " + BOSSBAR_ID);
        roles.clear(); roomNumber.clear(); alive.clear(); readyPlayers.clear(); eliminated.clear(); eliminatedOrder.clear();
    }

    @Override public void addPlayer(Player player) { }
    @Override public void removePlayer(Player player) { }

    private void dispatch(String cmd) {
        Bukkit.dispatchCommand(Bukkit.getConsoleSender(), cmd);
    }

    private void giveReadyItem(Player player) {
        ItemStack pearl = new ItemStack(Material.ENDER_PEARL);
        ItemMeta meta = pearl.getItemMeta();
        meta.displayName(Component.text("§a准备"));
        pearl.setItemMeta(meta);
        player.getInventory().setItem(0, pearl);
    }

    public void toggleReady(Player player) {
        if (currentPhase != Phase.READY) return;
        UUID id = player.getUniqueId();
        if (readyPlayers.contains(id)) {
            readyPlayers.remove(id);
            player.getInventory().setItem(0, new ItemStack(Material.ENDER_PEARL));
        } else {
            readyPlayers.add(id);
            player.getInventory().setItem(0, new ItemStack(Material.ENDER_EYE));
        }
        updateBossBar("已准备 " + readyPlayers.size() + "/" + Bukkit.getOnlinePlayers().size() + " 人", 0);
        if (readyPlayers.size() == Bukkit.getOnlinePlayers().size() && !readyPlayers.isEmpty()) {
            startReadyCountdown();
        }
    }

    private void updateBossBar(String title, double progress) {
        dispatch("bossbar set " + BOSSBAR_ID + " name \"" + title + "\"");
        dispatch("bossbar set " + BOSSBAR_ID + " value " + (int)(progress * 100));
    }

    private void startReadyCountdown() {
        if (phaseTask != null) phaseTask.cancel();
        phaseTask = new BukkitRunnable() { int count = ProphetConfig.READY_COUNTDOWN;
            @Override public void run() { if (count<=0) { startGame(); cancel(); return; } Bukkit.broadcast(Component.text("游戏将在 " + count + " 秒后开始！", NamedTextColor.YELLOW)); count--; }
        }.runTaskTimer(plugin, 0L, 20L);
    }

    private void startGame() {
        for (Player p : Bukkit.getOnlinePlayers()) p.getInventory().clear();
        List<Player> online = new ArrayList<>(Bukkit.getOnlinePlayers());
        Collections.shuffle(online);
        String[] colors = {"§c","§9","§e","§a","§b","§d","§6","§5"};
        for (int i = 0; i < online.size(); i++) {
            Player p = online.get(i);
            UUID id = p.getUniqueId();
            roomNumber.put(id, i + 1);
            alive.add(id);
            p.teleport(ProphetConfig.ROOMS[i]);
            p.displayName(Component.text(colors[i] + "[" + (i+1) + "] " + p.getName()));
            p.playerListName(Component.text(colors[i] + "[" + (i+1) + "] " + p.getName()));
            p.setPlayerTime(18000, false);
        }
        assignRoles(online);
        if (believerUUID != null && prophetUUID != null) {
            Player b = Bukkit.getPlayer(believerUUID), pr = Bukkit.getPlayer(prophetUUID);
            if (b != null && pr != null) b.sendMessage(Component.text("预言家是 " + pr.getName(), NamedTextColor.DARK_PURPLE));
        }
        startFirstNight();
    }

    private void assignRoles(List<Player> players) {
        int n = players.size();
        List<Role> rl = new ArrayList<>(List.of(Role.PROPHET, Role.BELIEVER));
        if (n >= 3) rl.add(Role.DOCTOR);
        if (n >= 4) rl.add(Role.HUNTER);
        if (n >= 5) rl.add(Role.IDIOT);
        while (rl.size() < n) rl.add(Role.VILLAGER);
        Collections.shuffle(rl);
        for (int i = 0; i < n; i++) {
            UUID id = players.get(i).getUniqueId();
            Role r = rl.get(i);
            roles.put(id, r);
            if (r == Role.PROPHET) prophetUUID = id;
            if (r == Role.BELIEVER) believerUUID = id;
            if (r == Role.DOCTOR) doctorUUID = id;
            if (r == Role.HUNTER) hunterUUID = id;
        }
        for (Player p : players) {
            Role r = roles.get(p.getUniqueId());
            p.sendMessage(Component.text("你的职业是：" + getRoleName(r), NamedTextColor.GOLD));
        }
    }

    private String getRoleName(Role r) { return switch(r){case PROPHET->"预言家";case BELIEVER->"信徒";case DOCTOR->"医者";case HUNTER->"猎人";case VILLAGER->"平民";case IDIOT->"白痴";}; }

    private void startFirstNight() {
        currentPhase = Phase.FIRST_NIGHT;
        Bukkit.broadcast(Component.text("第一个夜晚，预言家不能行动。", NamedTextColor.DARK_BLUE));
        startNightTimer();
    }

    private void startDay() {
        currentPhase = Phase.DAY_DISCUSS;
        cursedTarget = null; hunterTarget = null;
        for (UUID id : alive) { Player p = Bukkit.getPlayer(id); if (p != null) p.setPlayerTime(6000, false); }
        Bukkit.broadcast(Component.text("天亮了，请前往广场！", NamedTextColor.GREEN));
        phaseTask = new BukkitRunnable() {
            @Override public void run() {
                if (allAliveOnStand()) { if (!firstDay) announceNightEvents(); firstDay = false; startDiscussion(); cancel(); return; }
                for (UUID id : alive) { Player p = Bukkit.getPlayer(id); if (p != null && !isOnStand(p)) p.sendActionBar(Component.text("§e请站到自己的位置上")); }
            }
        }.runTaskTimer(plugin, 0L, 20L);
    }

    private boolean allAliveOnStand() { for (UUID id : alive) { Player p = Bukkit.getPlayer(id); if (p == null || !isOnStand(p)) return false; } return true; }
    private boolean isOnStand(Player p) { int idx = roomNumber.getOrDefault(p.getUniqueId(), 1) - 1; return idx >= 0 && idx < ProphetConfig.STANDS.length && p.getLocation().distance(ProphetConfig.STANDS[idx]) < 1.0; }

    private void announceNightEvents() {
        if (cursedTarget == null) return;
        Player v = Bukkit.getPlayer(cursedTarget); if (v == null) return;
        if (doctorUsed && cursedTarget.equals(doctorUUID)) {
            Bukkit.broadcast(Component.text("预言失败！"+v.getName()+"被医者救活！", NamedTextColor.GREEN));
            doctorUsed = true;
        } else if (hunterTarget != null) {
            Player k = Bukkit.getPlayer(hunterTarget); if (k != null) { eliminate(k); Bukkit.broadcast(Component.text(v.getName()+"被猎人带走！", NamedTextColor.RED)); }
            if (alive.contains(cursedTarget)) { eliminate(v); Bukkit.broadcast(Component.text("预言成真！"+v.getName()+"离奇死亡！", NamedTextColor.RED)); }
        } else { eliminate(v); Bukkit.broadcast(Component.text("预言成真！"+v.getName()+"离奇死亡！", NamedTextColor.RED)); }
    }

    private void startDiscussion() {
        currentPhase = Phase.DAY_DISCUSS;
        Bukkit.broadcast(Component.text("讨论开始！点击聊天框可跳过讨论", NamedTextColor.YELLOW));
        sendSkipButton();
        phaseTask = new BukkitRunnable() { int timer = ProphetConfig.DISCUSS_TIME;
            @Override public void run() { if (timer <= 0 || currentPhase != Phase.DAY_DISCUSS) { startVote(); cancel(); return; } updateBossBar("讨论时间 - " + timer + "秒", (double)timer/ProphetConfig.DISCUSS_TIME); timer--; }
        }.runTaskTimer(plugin, 0L, 20L);
    }

    private void sendSkipButton() {
        Component msg = Component.text("[跳过讨论]", NamedTextColor.GOLD).clickEvent(ClickEvent.runCommand("/skipdiscuss"));
        for (UUID id : alive) { Player p = Bukkit.getPlayer(id); if (p != null) p.sendMessage(msg); }
    }

    public void skipDiscussion() { if (currentPhase == Phase.DAY_DISCUSS) { if (phaseTask != null) phaseTask.cancel(); startVote(); } }

    private void startVote() {
        currentPhase = Phase.DAY_VOTE;
        Bukkit.broadcast(Component.text("投票开始！点击下方玩家ID投票", NamedTextColor.YELLOW));
        sendVoteButtons();
        phaseTask = new BukkitRunnable() { int timer = ProphetConfig.VOTE_TIME;
            @Override public void run() { if (timer <= 0 || currentPhase != Phase.DAY_VOTE) { tallyVotes(); cancel(); return; } updateBossBar("投票环节 - " + timer + "秒", (double)timer/ProphetConfig.VOTE_TIME); timer--; }
        }.runTaskTimer(plugin, 0L, 20L);
    }

    private void sendVoteButtons() {
        for (UUID id : alive) {
            Player p = Bukkit.getPlayer(id);
            if (p == null) continue;
            Component voteLine = Component.text("[投票: " + p.getName() + "]", NamedTextColor.AQUA)
                    .clickEvent(ClickEvent.runCommand("/vote " + p.getName()));
            for (UUID voter : alive) { Player v = Bukkit.getPlayer(voter); if (v != null) v.sendMessage(voteLine); }
        }
    }

    private final Map<UUID, UUID> votes = new HashMap<>();
    public void castVote(Player voter, String targetName) {
        if (currentPhase != Phase.DAY_VOTE) return;
        if (!alive.contains(voter.getUniqueId())) return;
        Player t = Bukkit.getPlayer(targetName);
        if (t == null || !alive.contains(t.getUniqueId())) return;
        votes.put(voter.getUniqueId(), t.getUniqueId());
        voter.sendMessage(Component.text("你投票给了 " + t.getName(), NamedTextColor.GREEN));
    }

    private void tallyVotes() {
        Map<UUID, Integer> c = new HashMap<>();
        for (UUID t : votes.values()) c.merge(t, 1, Integer::sum);
        votes.clear();
        UUID top = null; int max = 0;
        for (var e : c.entrySet()) if (e.getValue() > max) { max = e.getValue(); top = e.getKey(); }
        if (top != null) {
            Player el = Bukkit.getPlayer(top);
            if (el != null) { Bukkit.broadcast(Component.text(el.getName()+"被公投处决！", NamedTextColor.RED)); eliminate(el); if (roles.get(top) == Role.IDIOT) { idiotWin(el); return; } if (top.equals(prophetUUID)) { goodWin(); return; } }
        }
        if (prophetUUID != null && alive.contains(prophetUUID)) { long ga = alive.stream().filter(id -> !id.equals(prophetUUID) && !id.equals(believerUUID)).count(); if (ga == 0) { evilWin(); return; } }
        startNight();
    }

    private void startNight() {
        currentPhase = Phase.NIGHT;
        cursedTarget = null; hunterTarget = null;
        for (UUID id : alive) { Player p = Bukkit.getPlayer(id); if (p != null) { p.teleport(ProphetConfig.ROOMS[roomNumber.getOrDefault(id,1)-1]); p.setPlayerTime(18000, false); } }
        if (prophetUUID != null && alive.contains(prophetUUID) && !firstDay) sendProphetCurseButtons();
        Bukkit.broadcast(Component.text("夜晚降临...", NamedTextColor.DARK_BLUE));
        startNightTimer();
    }

    private void startNightTimer() {
        if (phaseTask != null) phaseTask.cancel();
        phaseTask = new BukkitRunnable() { int timer = ProphetConfig.FIRST_NIGHT_TIME;
            @Override public void run() { if (timer <= 0 || currentPhase != Phase.NIGHT && currentPhase != Phase.FIRST_NIGHT) { startDay(); cancel(); return; } updateBossBar("夜晚剩余时间 - " + timer + "秒", (double)timer/ProphetConfig.NIGHT_TIME); timer--; }
        }.runTaskTimer(plugin, 0L, 20L);
    }

    private void sendProphetCurseButtons() {
        Player prophet = Bukkit.getPlayer(prophetUUID);
        if (prophet == null) return;
        for (UUID id : alive) {
            Player p = Bukkit.getPlayer(id);
            if (p == null) continue;
            Component curse = Component.text("[预言: " + p.getName() + "]", NamedTextColor.DARK_PURPLE)
                    .clickEvent(ClickEvent.runCommand("/curse " + p.getName()));
            prophet.sendMessage(curse);
        }
    }

    public void curseTarget(Player prophet, String targetName) {
        if (firstDay) { prophet.sendMessage(Component.text("第一天不能预言！", NamedTextColor.RED)); return; }
        if (currentPhase != Phase.NIGHT) return;
        if (!prophet.getUniqueId().equals(prophetUUID)) return;
        Player t = Bukkit.getPlayer(targetName);
        if (t == null || !alive.contains(t.getUniqueId())) return;
        cursedTarget = t.getUniqueId();
        prophet.sendMessage(Component.text("你预言了 "+t.getName()+" 死亡", NamedTextColor.DARK_PURPLE));
        t.sendMessage(Component.text("你已被预言家诅咒！去敲别人的门吧。", NamedTextColor.RED));
    }

    public void doctorSave(Player doctor, String targetName) {
        if (doctorUsed) { doctor.sendMessage(Component.text("已使用过救治！", NamedTextColor.RED)); return; }
        if (!doctor.getUniqueId().equals(doctorUUID)) return;
        if (cursedTarget == null) return;
        if (targetName.equalsIgnoreCase("self") || targetName.equals(doctor.getName())) {
            if (cursedTarget.equals(doctor.getUniqueId())) { doctorUsed = true; cursedTarget = null; doctor.sendMessage(Component.text("自救成功！", NamedTextColor.GREEN)); }
        } else {
            Player t = Bukkit.getPlayer(targetName);
            if (t != null && cursedTarget.equals(t.getUniqueId()) && t.getLocation().distance(doctor.getLocation()) < 3) {
                doctorUsed = true; cursedTarget = null; doctor.sendMessage(Component.text("救治成功！", NamedTextColor.GREEN));
            } else doctor.sendMessage(Component.text("目标不在附近！", NamedTextColor.RED));
        }
    }

    public void hunterKill(Player hunter, String targetName) {
        if (currentPhase != Phase.NIGHT) return;
        if (!hunter.getUniqueId().equals(hunterUUID)) return;
        if (!cursedTarget.equals(hunter.getUniqueId())) { hunter.sendMessage(Component.text("你未被诅咒！", NamedTextColor.RED)); return; }
        Player t = Bukkit.getPlayer(targetName);
        if (t == null || !alive.contains(t.getUniqueId())) return;
        if (t.getLocation().distance(hunter.getLocation()) > 3) { hunter.sendMessage(Component.text("目标不在附近！", NamedTextColor.RED)); return; }
        hunterTarget = t.getUniqueId();
        hunter.sendMessage(Component.text("天亮将带走 "+t.getName(), NamedTextColor.RED));
    }

    private void eliminate(Player p) {
        UUID id = p.getUniqueId();
        if (!alive.contains(id)) return;
        alive.remove(id); eliminated.add(id); eliminatedOrder.add(p.getName());
        p.setGameMode(GameMode.SPECTATOR); p.getInventory().clear();
        p.displayName(Component.text("§7[已淘汰] " + p.getName()));
        p.playerListName(Component.text("§7[已淘汰] " + p.getName()));
    }

    private void goodWin() { currentPhase = Phase.END; Bukkit.broadcast(Component.text("预言家被处决，好人获胜！", NamedTextColor.GREEN)); scheduleEnd(); }
    private void evilWin() { currentPhase = Phase.END; Bukkit.broadcast(Component.text("好人全灭，预言家获胜！", NamedTextColor.DARK_PURPLE)); scheduleEnd(); }
    private void idiotWin(Player p) { currentPhase = Phase.END; Bukkit.broadcast(Component.text(p.getName()+"作为白痴被公投处决，独赢！", NamedTextColor.GOLD)); scheduleEnd(); }

    private void scheduleEnd() {
        if (phaseTask != null) phaseTask.cancel();
        dispatch("bossbar remove " + BOSSBAR_ID);
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            for (Player p : Bukkit.getOnlinePlayers()) { p.setGameMode(GameMode.ADVENTURE); p.getInventory().clear(); p.teleport(ProphetConfig.LOBBY); giveReadyItem(p); }
            end();
        }, 20L * 10);
    }

    public boolean isInGame(Player p) { return roomNumber.containsKey(p.getUniqueId()); }
    public boolean isAlive(Player p) { return alive.contains(p.getUniqueId()); }
    public Role getRole(Player p) { return roles.get(p.getUniqueId()); }
    public Phase getPhase() { return currentPhase; }
    public boolean isProphet(Player p) { return p.getUniqueId().equals(prophetUUID); }
    public boolean isDoctor(Player p) { return p.getUniqueId().equals(doctorUUID); }
    public boolean isHunter(Player p) { return p.getUniqueId().equals(hunterUUID); }
    public boolean isCursed(Player p) { return p.getUniqueId().equals(cursedTarget); }
    public boolean isStarted() { return currentPhase != Phase.READY; }
}