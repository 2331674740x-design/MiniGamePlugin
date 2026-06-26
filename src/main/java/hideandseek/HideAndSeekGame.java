package com.Lccc.minigame.game.hideandseek;

import com.Lccc.minigame.game.GameBase;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.title.Title;
import net.kyori.adventure.util.Ticks;
import org.bukkit.*;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeModifier;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.EquipmentSlotGroup;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.scoreboard.*;

import java.util.*;

public class HideAndSeekGame extends GameBase {

    private final Set<UUID> hunters = new HashSet<>();
    private final Set<UUID> hiders = new HashSet<>();
    private final Set<UUID> spectators = new HashSet<>();
    private final Set<UUID> aliveHiders = new HashSet<>();

    private final Map<UUID, Material> morphBlock = new HashMap<>();
    private final Map<UUID, Boolean> isFixed = new HashMap<>();
    private final Map<UUID, Long> morphCooldown = new HashMap<>();
    private final Map<UUID, Long> tauntCooldown = new HashMap<>();
    private final Map<UUID, org.bukkit.entity.ArmorStand> blockStands = new HashMap<>();
    private final Map<UUID, Location> fixedBlocks = new HashMap<>();

    private final Map<String, Integer> scores = new HashMap<>();

    private BukkitTask prepareTask;
    private BukkitTask gameTask;
    private BukkitTask arrowTask;
    private BukkitTask scoreTask;
    private BukkitTask exposeTask;
    private int prepareTimer;
    private int gameTimer;
    private boolean huntersReleased = false;

    private World gameWorld;
    private Scoreboard scoreboard;
    private Objective objective;

    private static final String BOSSBAR_PREPARE = "hide_prepare";
    private static final String BOSSBAR_GAME = "hide_game";

    private final HideAndSeekListener listener;

    public HideAndSeekGame(JavaPlugin plugin) {
        super(plugin);
        this.listener = new HideAndSeekListener(this);
        plugin.getServer().getPluginManager().registerEvents(listener, plugin);
    }

    private void dispatch(String cmd) {
        Bukkit.dispatchCommand(Bukkit.getConsoleSender(), cmd);
    }

    @Override
    public void start() {
        running = true;
        gameWorld = HideAndSeekConfig.LOBBY.getWorld();
        gameWorld.setGameRule(GameRule.NATURAL_REGENERATION, false);
        gameWorld.setGameRule(GameRule.DO_TILE_DROPS, false);
        gameWorld.setGameRule(GameRule.MOB_GRIEFING, false);

        setupScoreboard();

        for (Player player : Bukkit.getOnlinePlayers()) {
            addPlayer(player);
            player.setGameMode(GameMode.ADVENTURE);
            player.setFoodLevel(20);
            player.setSaturation(0);
            player.setScoreboard(scoreboard);
            scores.put(player.getName(), 0);
        }

        for (UUID hunterId : hunters) {
            Player hunter = Bukkit.getPlayer(hunterId);
            if (hunter != null) { hunter.getInventory().clear(); giveHunterGear(hunter); hunter.teleport(HideAndSeekConfig.HUNTER_BOX); }
        }
        for (UUID hiderId : hiders) {
            Player hider = Bukkit.getPlayer(hiderId);
            if (hider != null) { hider.getInventory().clear(); giveHiderGear(hider); hider.teleport(HideAndSeekConfig.GAME_SPAWN); morphBlock.put(hiderId, Material.WHITE_WOOL); isFixed.put(hiderId, false); aliveHiders.add(hiderId); spawnBlockStand(hider); }
        }

        prepareTimer = HideAndSeekConfig.PREPARE_TIME;
        applyNightVision();
        startPrepareCountdown();

        exposeTask = new BukkitRunnable() {
            @Override public void run() { if (!running) { cancel(); return; } for (UUID hiderId : aliveHiders) { Player hider = Bukkit.getPlayer(hiderId); if (hider != null && hider.getGameMode() != GameMode.SPECTATOR) { Location loc = hider.getLocation(); hider.getWorld().spawnParticle(Particle.FIREWORK, loc, 30, 0, 0, 0, 0.1); hider.getWorld().playSound(loc, Sound.ENTITY_FIREWORK_ROCKET_BLAST, 1.0f, 1.0f); } } }
        }.runTaskTimer(plugin, 20L * 180, 20L * 180);
    }

    @Override
    public void end() {
        running = false; huntersReleased = false;
        if (prepareTask != null) prepareTask.cancel(); if (gameTask != null) gameTask.cancel(); if (arrowTask != null) arrowTask.cancel(); if (scoreTask != null) scoreTask.cancel(); if (exposeTask != null) exposeTask.cancel();
        dispatch("bossbar remove " + BOSSBAR_PREPARE);
        dispatch("bossbar remove " + BOSSBAR_GAME);
        if (gameWorld != null) { gameWorld.setGameRule(GameRule.NATURAL_REGENERATION, true); gameWorld.setGameRule(GameRule.DO_TILE_DROPS, true); gameWorld.setGameRule(GameRule.MOB_GRIEFING, true); }
        for (Location loc : fixedBlocks.values()) loc.getBlock().setType(Material.AIR); fixedBlocks.clear();
        for (org.bukkit.entity.ArmorStand stand : blockStands.values()) if (stand != null && !stand.isDead()) stand.remove(); blockStands.clear();
        morphBlock.clear(); isFixed.clear(); morphCooldown.clear(); tauntCooldown.clear(); aliveHiders.clear(); hunters.clear(); hiders.clear(); spectators.clear();
        for (Player p : Bukkit.getOnlinePlayers()) p.setScoreboard(Bukkit.getScoreboardManager().getMainScoreboard());
    }

    @Override public void addPlayer(Player player) { if (isInTeam(player, HideAndSeekConfig.HUNTER_TEAM)) hunters.add(player.getUniqueId()); else if (isInTeam(player, HideAndSeekConfig.HIDE_TEAM)) hiders.add(player.getUniqueId()); else spectators.add(player.getUniqueId()); }
    @Override public void removePlayer(Player player) { UUID id = player.getUniqueId(); hunters.remove(id); hiders.remove(id); aliveHiders.remove(id); spectators.remove(id); if (blockStands.containsKey(id)) { blockStands.get(id).remove(); blockStands.remove(id); } if (fixedBlocks.containsKey(id)) { fixedBlocks.get(id).getBlock().setType(Material.AIR); fixedBlocks.remove(id); } morphBlock.remove(id); isFixed.remove(id); morphCooldown.remove(id); tauntCooldown.remove(id); }

    private void setupScoreboard() { scoreboard = Bukkit.getScoreboardManager().getNewScoreboard(); objective = scoreboard.registerNewObjective("minigame", "dummy", Component.text("§e§l积分榜")); objective.setDisplaySlot(DisplaySlot.SIDEBAR); }
    private void updateScoreboard() { for (Player p : Bukkit.getOnlinePlayers()) objective.getScore(p.getName()).setScore(scores.getOrDefault(p.getName(), 0)); }
    public void addScore(Player player, int amount) { scores.merge(player.getName(), amount, Integer::sum); updateScoreboard(); }

    private void giveHunterGear(Player hunter) {
        hunter.getInventory().setChestplate(new ItemStack(Material.IRON_CHESTPLATE)); hunter.getInventory().setLeggings(new ItemStack(Material.IRON_LEGGINGS)); hunter.getInventory().setBoots(new ItemStack(Material.IRON_BOOTS)); hunter.getInventory().setHelmet(new ItemStack(Material.IRON_HELMET));
        ItemStack sword = new ItemStack(Material.IRON_SWORD); ItemMeta sm = sword.getItemMeta(); sm.addAttributeModifier(Attribute.ATTACK_DAMAGE, new AttributeModifier(new NamespacedKey("minigame", "hunter_sword"), 9, AttributeModifier.Operation.ADD_NUMBER, EquipmentSlotGroup.MAINHAND)); sword.setItemMeta(sm); hunter.getInventory().setItem(0, sword);
        ItemStack bow = new ItemStack(Material.BOW); bow.addEnchantment(Enchantment.INFINITY, 1); hunter.getInventory().setItem(1, bow); hunter.getInventory().setItem(8, new ItemStack(Material.ARROW));
    }

    private void giveHiderGear(Player hider) {
        ItemStack bow = new ItemStack(Material.BOW); bow.addEnchantment(Enchantment.PUNCH, 1); hider.getInventory().setItem(0, bow); hider.getInventory().setItem(8, new ItemStack(Material.ARROW));
        ItemStack feather = new ItemStack(Material.FEATHER); ItemMeta fm = feather.getItemMeta(); fm.displayName(Component.text("§6嘲讽")); feather.setItemMeta(fm); hider.getInventory().setItem(7, feather);
        hider.addPotionEffect(new PotionEffect(PotionEffectType.INVISIBILITY, PotionEffect.INFINITE_DURATION, 0, false, false));
    }

    private void startPrepareCountdown() {
        dispatch("bossbar add " + BOSSBAR_PREPARE + " \"猎人入场倒计时: " + prepareTimer + "秒\"");
        dispatch("bossbar set " + BOSSBAR_PREPARE + " color red");
        dispatch("bossbar set " + BOSSBAR_PREPARE + " max 1");
        for (Player p : Bukkit.getOnlinePlayers()) dispatch("bossbar set " + BOSSBAR_PREPARE + " players " + p.getName());
        prepareTask = new BukkitRunnable() {
            @Override public void run() { prepareTimer--; if (prepareTimer <= 0) { dispatch("bossbar remove " + BOSSBAR_PREPARE); releaseHunters(); cancel(); return; } dispatch("bossbar set " + BOSSBAR_PREPARE + " name \"猎人入场倒计时: " + prepareTimer + "秒\""); dispatch("bossbar set " + BOSSBAR_PREPARE + " value " + (int)((double)prepareTimer / HideAndSeekConfig.PREPARE_TIME * 100)); }
        }.runTaskTimer(plugin, 20L, 20L);
    }

    private void releaseHunters() {
        huntersReleased = true;
        for (UUID id : hunters) { Player h = Bukkit.getPlayer(id); if (h != null) { h.teleport(HideAndSeekConfig.GAME_SPAWN); h.sendMessage(Component.text("猎人已释放！", NamedTextColor.RED)); } }
        for (UUID id : hiders) { Player h = Bukkit.getPlayer(id); if (h != null) h.sendMessage(Component.text("猎人已释放！小心！", NamedTextColor.YELLOW)); }
        gameTimer = HideAndSeekConfig.GAME_TIME; startGameCountdown(); startArrowSupply(); startScoreTask();
    }

    private void startGameCountdown() {
        dispatch("bossbar add " + BOSSBAR_GAME + " \"搜寻倒计时: " + formatTime(gameTimer) + "\"");
        dispatch("bossbar set " + BOSSBAR_GAME + " color blue");
        dispatch("bossbar set " + BOSSBAR_GAME + " max 1");
        for (Player p : Bukkit.getOnlinePlayers()) dispatch("bossbar set " + BOSSBAR_GAME + " players " + p.getName());
        gameTask = new BukkitRunnable() {
            @Override public void run() { gameTimer--; if (gameTimer <= 0) { dispatch("bossbar remove " + BOSSBAR_GAME); hidersWin(); cancel(); return; } dispatch("bossbar set " + BOSSBAR_GAME + " name \"搜寻倒计时: " + formatTime(gameTimer) + "\""); dispatch("bossbar set " + BOSSBAR_GAME + " value " + (int)((double)gameTimer / HideAndSeekConfig.GAME_TIME * 100)); }
        }.runTaskTimer(plugin, 20L, 20L);
    }

    private void startArrowSupply() { arrowTask = new BukkitRunnable() { @Override public void run() { for (UUID id : hiders) { Player h = Bukkit.getPlayer(id); if (h != null && h.getGameMode() != GameMode.SPECTATOR) h.getInventory().addItem(new ItemStack(Material.ARROW)); } } }.runTaskTimer(plugin, 20L * 15, 20L * 15); }
    private void startScoreTask() { scoreTask = new BukkitRunnable() { @Override public void run() { for (UUID id : aliveHiders) { Player h = Bukkit.getPlayer(id); if (h != null && h.getGameMode() != GameMode.SPECTATOR) addScore(h, 4); } } }.runTaskTimer(plugin, 20L * 60, 20L * 60); }

    public void taunt(Player player) {
        if (!hiders.contains(player.getUniqueId())) return;
        long now = System.currentTimeMillis(); if (tauntCooldown.containsKey(player.getUniqueId()) && now < tauntCooldown.get(player.getUniqueId())) { long rem = (tauntCooldown.get(player.getUniqueId())-now)/1000; player.sendActionBar(Component.text("嘲讽冷却还剩 " + rem + " 秒", NamedTextColor.RED)); return; }
        tauntCooldown.put(player.getUniqueId(), now + HideAndSeekConfig.TAUNT_COOLDOWN * 1000L);
        Sound[] sounds = {Sound.ENTITY_PIG_AMBIENT, Sound.ENTITY_COW_AMBIENT, Sound.ENTITY_CHICKEN_AMBIENT, Sound.ENTITY_SHEEP_AMBIENT};
        player.getWorld().playSound(player.getLocation(), sounds[new Random().nextInt(sounds.length)], 1.0f, 1.0f);
        addScore(player, 1); player.sendActionBar(Component.text("嘲讽成功！+1分", NamedTextColor.GOLD));
    }

    public void morph(Player player) {
        UUID id = player.getUniqueId(); if (!hiders.contains(id) || isFixed.getOrDefault(id, false)) return;
        long now = System.currentTimeMillis(); if (morphCooldown.containsKey(id) && now < morphCooldown.get(id)) { long rem = (morphCooldown.get(id)-now)/1000; player.sendActionBar(Component.text("伪装冷却还剩 " + rem + " 秒", NamedTextColor.RED)); return; }
        Material below = player.getLocation().subtract(0,0.1,0).getBlock().getType(); if (!below.isBlock() || below == Material.AIR) { player.sendActionBar(Component.text("无法伪装", NamedTextColor.RED)); return; }
        morphBlock.put(id, below); morphCooldown.put(id, now + HideAndSeekConfig.MORPH_COOLDOWN * 1000L); updateBlockStand(player); player.sendActionBar(Component.text("伪装成功", NamedTextColor.GREEN));
    }

    public void setFixed(Player player) {
        UUID id = player.getUniqueId(); if (!hiders.contains(id) || isFixed.getOrDefault(id, false)) return; isFixed.put(id, true);
        if (blockStands.containsKey(id)) { blockStands.get(id).remove(); blockStands.remove(id); }
        Location bl = player.getLocation().getBlock().getLocation(); Material mat = morphBlock.getOrDefault(id, Material.WHITE_WOOL); bl.getBlock().setType(mat); fixedBlocks.put(id, bl.clone());
        player.teleport(bl.add(0.5,1,0.5)); player.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, PotionEffect.INFINITE_DURATION, 255, false, false));
    }

    public void setUnfixed(Player player) {
        UUID id = player.getUniqueId(); if (!hiders.contains(id) || !isFixed.getOrDefault(id, false)) return; isFixed.put(id, false);
        if (fixedBlocks.containsKey(id)) { fixedBlocks.get(id).getBlock().setType(Material.AIR); fixedBlocks.remove(id); }
        player.removePotionEffect(PotionEffectType.SLOWNESS); spawnBlockStand(player);
    }

    private void spawnBlockStand(Player player) {
        Location loc = player.getLocation().add(0,-1,0); org.bukkit.entity.ArmorStand stand = player.getWorld().spawn(loc, org.bukkit.entity.ArmorStand.class);
        stand.setInvisible(true); stand.setInvulnerable(true); stand.setGravity(false); stand.setMarker(true);
        stand.getEquipment().setHelmet(new ItemStack(morphBlock.getOrDefault(player.getUniqueId(), Material.WHITE_WOOL))); blockStands.put(player.getUniqueId(), stand);
        new BukkitRunnable() { @Override public void run() { if (!player.isOnline() || stand.isDead() || !running) { stand.remove(); cancel(); return; } stand.teleport(player.getLocation().add(0,-1,0)); } }.runTaskTimer(plugin, 0L, 1L);
    }

    private void updateBlockStand(Player player) { org.bukkit.entity.ArmorStand stand = blockStands.get(player.getUniqueId()); if (stand != null && !stand.isDead()) stand.getEquipment().setHelmet(new ItemStack(morphBlock.getOrDefault(player.getUniqueId(), Material.WHITE_WOOL))); }

    public void checkHuntersWin() { if (!running) return; if (aliveHiders.stream().map(Bukkit::getPlayer).filter(p -> p != null && p.getGameMode() != GameMode.SPECTATOR).count() == 0) huntersWin(); }

    private void huntersWin() {
        running = false; if (gameTask!=null) gameTask.cancel(); if (arrowTask!=null) arrowTask.cancel(); if (scoreTask!=null) scoreTask.cancel(); if (exposeTask!=null) exposeTask.cancel();
        dispatch("bossbar remove " + BOSSBAR_PREPARE); dispatch("bossbar remove " + BOSSBAR_GAME);
        Title title = Title.title(Component.text("猎人获胜！", NamedTextColor.RED), Component.empty(), Title.Times.of(Ticks.duration(10), Ticks.duration(40), Ticks.duration(10))); for (Player p : Bukkit.getOnlinePlayers()) p.showTitle(title);
        for (UUID id : hunters) { Player h = Bukkit.getPlayer(id); if (h != null && h.getGameMode() != GameMode.SPECTATOR) startFirework(h); }
        announceRankings(); Bukkit.getScheduler().runTaskLater(plugin, () -> returnToLobby(), 20L * 4);
    }

    private void hidersWin() {
        running = false; if (gameTask!=null) gameTask.cancel(); if (arrowTask!=null) arrowTask.cancel(); if (scoreTask!=null) scoreTask.cancel(); if (exposeTask!=null) exposeTask.cancel();
        dispatch("bossbar remove " + BOSSBAR_PREPARE); dispatch("bossbar remove " + BOSSBAR_GAME);
        for (UUID id : aliveHiders) { Player h = Bukkit.getPlayer(id); if (h != null && h.getGameMode() != GameMode.SPECTATOR) { h.setGlowing(true); startFirework(h); } }
        Title title = Title.title(Component.text("躲藏者获胜！", NamedTextColor.GREEN), Component.empty(), Title.Times.of(Ticks.duration(10), Ticks.duration(40), Ticks.duration(10))); for (Player p : Bukkit.getOnlinePlayers()) p.showTitle(title);
        announceRankings(); Bukkit.getScheduler().runTaskLater(plugin, () -> { for (UUID id : hiders) { Player h = Bukkit.getPlayer(id); if (h != null) h.setGlowing(false); } returnToLobby(); }, 20L * 4);
    }

    private void startFirework(Player player) { new BukkitRunnable() { int c=0; @Override public void run() { if (c>=6) { cancel(); return; } Location l = player.getLocation().add(0,0.5,0); player.getWorld().spawnParticle(Particle.DUST, l, 30, new Particle.DustOptions(Color.WHITE,2)); player.getWorld().spawnParticle(Particle.DUST, l, 30, new Particle.DustOptions(Color.RED,2)); player.getWorld().spawnParticle(Particle.DUST, l, 30, new Particle.DustOptions(Color.YELLOW,2)); c++; } }.runTaskTimer(plugin, 0L, 10L); }
    private void announceRankings() { List<Map.Entry<String,Integer>> list = new ArrayList<>(scores.entrySet()); list.sort((a,b)->b.getValue().compareTo(a.getValue())); Bukkit.broadcast(Component.text("=== 最终排名 ===", NamedTextColor.GOLD)); for (int i=0;i<list.size();i++) { var e = list.get(i); NamedTextColor col = i==0?NamedTextColor.YELLOW:i==1?NamedTextColor.GRAY:i==2?NamedTextColor.GOLD:NamedTextColor.WHITE; Bukkit.broadcast(Component.text((i+1)+". "+e.getKey()+" - "+e.getValue()+"分", col)); } }

    public void eliminatePlayer(Player player) { /* 保持不变 */ }

    private void returnToLobby() { for (Player p : Bukkit.getOnlinePlayers()) { org.bukkit.scoreboard.Scoreboard sb = p.getScoreboard(); for (Team t : sb.getTeams()) if (t.hasPlayer(p)) t.removePlayer(p); p.getInventory().clear(); ItemStack eye = new ItemStack(Material.ENDER_EYE); ItemMeta em = eye.getItemMeta(); em.displayName(Component.text("§5开始游戏")); eye.setItemMeta(em); p.getInventory().setItem(0, eye); p.setGameMode(GameMode.ADVENTURE); p.teleport(HideAndSeekConfig.LOBBY); } end(); }
    private boolean isInTeam(Player p, String t) { org.bukkit.scoreboard.Scoreboard sb = p.getScoreboard(); Team team = sb.getTeam(t); return team != null && team.hasPlayer(p); }
    private String formatTime(int s) { return s/60+":"+String.format("%02d",s%60); }
    public boolean isHunter(Player p) { return hunters.contains(p.getUniqueId()); }
    public boolean isHider(Player p) { return hiders.contains(p.getUniqueId()); }
    public boolean isFixed(Player p) { return isFixed.getOrDefault(p.getUniqueId(), false); }
    public boolean hasHuntersReleased() { return huntersReleased; }
}