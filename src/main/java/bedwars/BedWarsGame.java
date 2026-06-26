package com.Lccc.minigame.game.bedwars;

import com.Lccc.minigame.game.GameBase;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.title.Title;
import net.kyori.adventure.util.Ticks;
import org.bukkit.*;
import org.bukkit.block.data.BlockData;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.LeatherArmorMeta;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.scoreboard.*;

import java.util.*;

public class BedWarsGame extends GameBase {

    public enum Team { RED, BLUE, NONE }

    private final Map<UUID, Team> playerTeams = new HashMap<>();
    private final Map<UUID, Team> lobbyTeamChoice = new HashMap<>();
    private final Set<UUID> redPlayers = new HashSet<>();
    private final Set<UUID> bluePlayers = new HashSet<>();
    private final Set<UUID> spectators = new HashSet<>();
    private final Set<UUID> alive = new HashSet<>();
    private final Set<UUID> readyPlayers = new HashSet<>();

    private boolean redBedAlive = true;
    private boolean blueBedAlive = true;
    private boolean gameStarted = false;
    private boolean starting = false;

    private int redSharpness = 0, blueSharpness = 0;
    private int redProtection = 0, blueProtection = 0;
    private int redHaste = 0, blueHaste = 0;
    private int redSlowFalling = 0, blueSlowFalling = 0;
    private int redResourceUpgrade = 0, blueResourceUpgrade = 0;
    private int emeraldUpgradeLevel = 0;

    private final Map<UUID, Integer> kills = new HashMap<>();
    private final Map<UUID, Integer> finalKills = new HashMap<>();
    private final Map<UUID, Integer> bedBreaks = new HashMap<>();

    private final Map<UUID, String> armorTier = new HashMap<>();
    private final Map<UUID, String> pickaxeTier = new HashMap<>();
    private final Map<UUID, String> axeTier = new HashMap<>();
    private final Map<UUID, Boolean> hasShears = new HashMap<>();

    private final Set<Location> placedBlocks = new HashSet<>();
    private final Map<Location, Material> originalBeds = new HashMap<>();

    private BukkitTask resourceTask;
    private BukkitTask readyCountdownTask;
    private BukkitTask enchantTask;
    private final BedWarsListener listener;
    private final BedWarsShop shop;

    private static final String BOSSBAR_ID = "bedwars_main";

    public BedWarsGame(JavaPlugin plugin) {
        super(plugin);
        this.shop = new BedWarsShop(this);
        this.listener = new BedWarsListener(this);
        plugin.getServer().getPluginManager().registerEvents(listener, plugin);
    }

    private void dispatch(String cmd) {
        Bukkit.dispatchCommand(Bukkit.getConsoleSender(), cmd);
    }

    @Override
    public void start() {
        running = true; gameStarted = false; starting = false; emeraldUpgradeLevel = 0;
        placedBlocks.clear(); originalBeds.clear();
        redBedAlive = true; blueBedAlive = true;
        playerTeams.clear(); lobbyTeamChoice.clear(); redPlayers.clear(); bluePlayers.clear();
        spectators.clear(); alive.clear(); readyPlayers.clear();
        kills.clear(); finalKills.clear(); bedBreaks.clear();
        armorTier.clear(); pickaxeTier.clear(); axeTier.clear(); hasShears.clear();

        saveBedState(BedWarsConfig.RED_BED_FOOT);
        saveBedState(BedWarsConfig.BLUE_BED_FOOT);

        dispatch("bossbar add " + BOSSBAR_ID + " \"起床战争\"");
        dispatch("bossbar set " + BOSSBAR_ID + " color green");
        dispatch("bossbar set " + BOSSBAR_ID + " max 1");

        for (Player p : Bukkit.getOnlinePlayers()) {
            if (isSpectator(p)) continue;
            addPlayer(p);
            lobbyTeamChoice.put(p.getUniqueId(), Team.NONE);
            p.setGameMode(GameMode.ADVENTURE); p.teleport(BedWarsConfig.LOBBY); p.getInventory().clear();
            ItemStack pearl = new ItemStack(Material.ENDER_PEARL); ItemMeta pm = pearl.getItemMeta();
            pm.displayName(Component.text("§a准备")); pearl.setItemMeta(pm); p.getInventory().setItem(0, pearl);
            ItemStack wool = new ItemStack(Material.WHITE_WOOL); ItemMeta wm = wool.getItemMeta();
            wm.displayName(Component.text("§e选择队伍")); wool.setItemMeta(wm); p.getInventory().setItem(1, wool);
            setupScoreboard(p);
            dispatch("bossbar set " + BOSSBAR_ID + " players " + p.getName());
        }
        updateLobbyBossBar("已准备 " + readyPlayers.size() + "/" + getActivePlayerCount() + " 人");
    }

    private int getActivePlayerCount() {
        return (int) Bukkit.getOnlinePlayers().stream().filter(p -> !isSpectator(p)).count();
    }

    private boolean isSpectator(Player p) {
        return p.getGameMode() == GameMode.SPECTATOR;
    }

    private void saveBedState(Location loc) { originalBeds.put(loc.clone(), loc.getBlock().getType()); }

    @Override
    public void end() {
        running = false; removeNPCs();
        Bukkit.getWorld("world").setGameRule(GameRule.NATURAL_REGENERATION, true);
        if (resourceTask != null) resourceTask.cancel();
        if (readyCountdownTask != null) readyCountdownTask.cancel();
        if (enchantTask != null) enchantTask.cancel();
        for (Location loc : placedBlocks) loc.getBlock().setType(Material.AIR);
        placedBlocks.clear();
        BlockData redFoot = Material.RED_BED.createBlockData();
        ((org.bukkit.block.data.type.Bed) redFoot).setPart(org.bukkit.block.data.type.Bed.Part.FOOT);
        ((org.bukkit.block.data.type.Bed) redFoot).setFacing(org.bukkit.block.BlockFace.NORTH);
        BedWarsConfig.RED_BED_FOOT.getBlock().setBlockData(redFoot);
        BlockData redHead = Material.RED_BED.createBlockData();
        ((org.bukkit.block.data.type.Bed) redHead).setPart(org.bukkit.block.data.type.Bed.Part.HEAD);
        ((org.bukkit.block.data.type.Bed) redHead).setFacing(org.bukkit.block.BlockFace.NORTH);
        BedWarsConfig.RED_BED_HEAD.getBlock().setBlockData(redHead);
        BlockData blueFoot = Material.BLUE_BED.createBlockData();
        ((org.bukkit.block.data.type.Bed) blueFoot).setPart(org.bukkit.block.data.type.Bed.Part.FOOT);
        ((org.bukkit.block.data.type.Bed) blueFoot).setFacing(org.bukkit.block.BlockFace.SOUTH);
        BedWarsConfig.BLUE_BED_FOOT.getBlock().setBlockData(blueFoot);
        BlockData blueHead = Material.BLUE_BED.createBlockData();
        ((org.bukkit.block.data.type.Bed) blueHead).setPart(org.bukkit.block.data.type.Bed.Part.HEAD);
        ((org.bukkit.block.data.type.Bed) blueHead).setFacing(org.bukkit.block.BlockFace.SOUTH);
        BedWarsConfig.BLUE_BED_HEAD.getBlock().setBlockData(blueHead);
        originalBeds.clear();
        World w = Bukkit.getWorld("world");
        for (org.bukkit.entity.Entity e : w.getEntities()) if (e instanceof org.bukkit.entity.Item) e.remove();
        for (Player p : Bukkit.getOnlinePlayers()) {
            org.bukkit.scoreboard.Scoreboard sb = p.getScoreboard();
            for (org.bukkit.scoreboard.Team t : sb.getTeams()) if (t.hasPlayer(p)) t.removePlayer(p);
            p.setScoreboard(Bukkit.getScoreboardManager().getMainScoreboard());
        }
        dispatch("bossbar remove " + BOSSBAR_ID);
        playerTeams.clear(); lobbyTeamChoice.clear(); redPlayers.clear(); bluePlayers.clear();
        spectators.clear(); alive.clear(); readyPlayers.clear();
    }
    public void addPlayer(Player player, Team team) {
        playerTeams.put(player.getUniqueId(), team); alive.add(player.getUniqueId());
        kills.put(player.getUniqueId(), 0); finalKills.put(player.getUniqueId(), 0); bedBreaks.put(player.getUniqueId(), 0);
        if (team == Team.RED) redPlayers.add(player.getUniqueId());
        else if (team == Team.BLUE) bluePlayers.add(player.getUniqueId());
    }
    @Override public void addPlayer(Player player) { addPlayer(player, Team.RED); }
    @Override public void removePlayer(Player player) {
        UUID id = player.getUniqueId();
        playerTeams.remove(id); lobbyTeamChoice.remove(id); redPlayers.remove(id); bluePlayers.remove(id);
        alive.remove(id); spectators.remove(id); readyPlayers.remove(id);
    }

    public void addPlacedBlock(Location loc) { placedBlocks.add(loc.clone()); }
    public boolean isPlacedBlock(Location loc) { return placedBlocks.contains(loc); }
    public boolean canBreak(Player player, Location loc) {
        if (isBedBlock(loc)) return playerTeams.get(player.getUniqueId()) != getBedTeam(loc);
        return isPlacedBlock(loc);
    }
    private boolean isBedBlock(Location loc) {
        return loc.equals(BedWarsConfig.RED_BED_HEAD) || loc.equals(BedWarsConfig.RED_BED_FOOT) ||
                loc.equals(BedWarsConfig.BLUE_BED_HEAD) || loc.equals(BedWarsConfig.BLUE_BED_FOOT);
    }
    private Team getBedTeam(Location loc) {
        return loc.equals(BedWarsConfig.RED_BED_HEAD) || loc.equals(BedWarsConfig.RED_BED_FOOT) ? Team.RED : Team.BLUE;
    }

    public void openTeamSelect(Player player) {
        Inventory gui = Bukkit.createInventory(null, 27, Component.text("选择队伍"));
        ItemStack red = new ItemStack(Material.RED_WOOL); ItemMeta rm = red.getItemMeta(); rm.displayName(Component.text("§c红队")); red.setItemMeta(rm);
        ItemStack blue = new ItemStack(Material.BLUE_WOOL); ItemMeta bm = blue.getItemMeta(); bm.displayName(Component.text("§9蓝队")); blue.setItemMeta(bm);
        gui.setItem(11, red); gui.setItem(15, blue);
        player.openInventory(gui);
    }

    public void selectTeam(Player player, Team team) {
        lobbyTeamChoice.put(player.getUniqueId(), team);
        ItemStack wool = team == Team.RED ? new ItemStack(Material.RED_WOOL) : new ItemStack(Material.BLUE_WOOL);
        ItemMeta m = wool.getItemMeta(); m.displayName(Component.text(team == Team.RED ? "§c红队" : "§9蓝队")); wool.setItemMeta(m);
        player.getInventory().setItem(1, wool);
        player.displayName(Component.text(player.getName(), team == Team.RED ? NamedTextColor.RED : NamedTextColor.BLUE));
        player.playerListName(Component.text(player.getName(), team == Team.RED ? NamedTextColor.RED : NamedTextColor.BLUE));
        player.closeInventory();
    }

    public void toggleReady(Player player) {
        if (gameStarted || isSpectator(player)) return;
        UUID id = player.getUniqueId();
        if (readyPlayers.contains(id)) {
            readyPlayers.remove(id); starting = false;
            ItemStack pearl = new ItemStack(Material.ENDER_PEARL); ItemMeta pm = pearl.getItemMeta(); pm.displayName(Component.text("§a准备")); pearl.setItemMeta(pm);
            player.getInventory().setItem(0, pearl);
            if (readyCountdownTask != null) { readyCountdownTask.cancel(); readyCountdownTask = null; }
        } else {
            readyPlayers.add(id);
            ItemStack eye = new ItemStack(Material.ENDER_EYE); ItemMeta em = eye.getItemMeta(); em.displayName(Component.text("§c取消准备")); em.setEnchantmentGlintOverride(true); eye.setItemMeta(em);
            player.getInventory().setItem(0, eye); player.sendActionBar(Component.text("准备就绪", NamedTextColor.GREEN));
        }
        updateLobbyBossBar("已准备 " + readyPlayers.size() + "/" + getActivePlayerCount() + " 人");
        if (readyPlayers.size() == getActivePlayerCount() && !starting) startReadyCountdown();
    }

    private void updateLobbyBossBar(String title) {
        dispatch("bossbar set " + BOSSBAR_ID + " name \"" + title + "\"");
        dispatch("bossbar set " + BOSSBAR_ID + " value 100");
    }

    private void startReadyCountdown() {
        starting = true;
        readyCountdownTask = new BukkitRunnable() { int count = 10;
            @Override public void run() { if (count <= 0) { startGame(); cancel(); return; } Bukkit.broadcast(Component.text("游戏将在 " + count + " 秒后开始！", NamedTextColor.YELLOW)); if (count <= 3) for (Player p : Bukkit.getOnlinePlayers()) p.playSound(p.getLocation(), Sound.BLOCK_NOTE_BLOCK_HARP, 1.0f, 1.0f); count--; }
        }.runTaskTimer(plugin, 0L, 20L);
    }

    private void startGame() {
        if (gameStarted) return;
        Bukkit.getWorld("world").setGameRule(GameRule.NATURAL_REGENERATION, false);
        gameStarted = true; starting = false;
        dispatch("bossbar remove " + BOSSBAR_ID);
        if (readyCountdownTask != null) readyCountdownTask.cancel();
        int idx = 0;
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (isSpectator(p)) continue;
            Team choice = lobbyTeamChoice.getOrDefault(p.getUniqueId(), Team.NONE);
            Team team = choice == Team.NONE ? (idx % 2 == 0 ? Team.RED : Team.BLUE) : choice;
            if (choice == Team.NONE) idx++;
            playerTeams.put(p.getUniqueId(), team);
            if (team == Team.RED) redPlayers.add(p.getUniqueId()); else bluePlayers.add(p.getUniqueId());
            alive.add(p.getUniqueId()); kills.put(p.getUniqueId(), 0); finalKills.put(p.getUniqueId(), 0); bedBreaks.put(p.getUniqueId(), 0);
        }
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (isSpectator(p)) continue;
            Team team = playerTeams.get(p.getUniqueId());
            p.getInventory().clear(); p.setGameMode(GameMode.SURVIVAL); p.setFoodLevel(20); p.setSaturation(5); p.setHealth(20);
            p.teleport(team == Team.RED ? BedWarsConfig.RED_SPAWN : BedWarsConfig.BLUE_SPAWN);
            p.playSound(p.getLocation(), Sound.ENTITY_GENERIC_EXPLODE, 1.0f, 1.0f);
            giveDefaultGear(p, team); setupScoreboard(p);
            p.displayName(Component.text(p.getName(), team == Team.RED ? NamedTextColor.RED : NamedTextColor.BLUE));
            p.playerListName(Component.text(p.getName(), team == Team.RED ? NamedTextColor.RED : NamedTextColor.BLUE));
        }
        spawnNPCs(); startResourceGeneration(); startEnchantTask(); updateAllScoreboards();
        Bukkit.broadcast(Component.text("起床战争开始！保护你的床！", NamedTextColor.GOLD));
    }

    private void giveDefaultGear(Player player, Team team) {
        Color color = team == Team.RED ? Color.RED : Color.BLUE;
        ItemStack helmet = new ItemStack(Material.LEATHER_HELMET); LeatherArmorMeta hm = (LeatherArmorMeta) helmet.getItemMeta(); hm.setColor(color); helmet.setItemMeta(hm);
        ItemStack chest = new ItemStack(Material.LEATHER_CHESTPLATE); LeatherArmorMeta cm = (LeatherArmorMeta) chest.getItemMeta(); cm.setColor(color); chest.setItemMeta(cm);
        ItemStack legs = new ItemStack(Material.LEATHER_LEGGINGS); LeatherArmorMeta lm = (LeatherArmorMeta) legs.getItemMeta(); lm.setColor(color); legs.setItemMeta(lm);
        ItemStack boots = new ItemStack(Material.LEATHER_BOOTS); LeatherArmorMeta bm = (LeatherArmorMeta) boots.getItemMeta(); bm.setColor(color); boots.setItemMeta(bm);
        player.getInventory().setHelmet(helmet); player.getInventory().setChestplate(chest);
        player.getInventory().setLeggings(legs); player.getInventory().setBoots(boots);
        player.getInventory().addItem(new ItemStack(Material.WOODEN_SWORD));
        pickaxeTier.putIfAbsent(player.getUniqueId(), "none"); axeTier.putIfAbsent(player.getUniqueId(), "none");
        armorTier.putIfAbsent(player.getUniqueId(), "none"); hasShears.putIfAbsent(player.getUniqueId(), false);
        applyUpgradeEnchants(player);
    }

    public void applyUpgradeEnchants(Player player) {
        Team team = playerTeams.get(player.getUniqueId());
        if (team == null) return;
        int sharp = team == Team.RED ? redSharpness : blueSharpness;
        int prot = team == Team.RED ? redProtection : blueProtection;
        int haste = team == Team.RED ? redHaste : blueHaste;
        int ff = team == Team.RED ? redSlowFalling : blueSlowFalling;
        for (ItemStack item : player.getInventory().getContents()) {
            if (item != null && isSword(item.getType()) && sharp > 0) item.addUnsafeEnchantment(Enchantment.SHARPNESS, sharp);
            if (item != null && (isPickaxe(item.getType()) || isAxe(item.getType())) && haste > 0) item.addUnsafeEnchantment(Enchantment.EFFICIENCY, haste);
        }
        for (ItemStack armor : player.getInventory().getArmorContents())
            if (armor != null && prot > 0) armor.addUnsafeEnchantment(Enchantment.PROTECTION, prot);
        ItemStack boots = player.getInventory().getBoots();
        if (boots != null && ff > 0) boots.addUnsafeEnchantment(Enchantment.FEATHER_FALLING, ff);
        player.updateInventory();
    }

    private void startEnchantTask() {
        enchantTask = new BukkitRunnable() {
            @Override public void run() { if (!running) { cancel(); return; } for (Player p : Bukkit.getOnlinePlayers()) if (alive.contains(p.getUniqueId())) applyUpgradeEnchants(p); }
        }.runTaskTimer(plugin, 40L, 40L);
    }

    private boolean isSword(Material m) { return m == Material.WOODEN_SWORD || m == Material.STONE_SWORD || m == Material.IRON_SWORD || m == Material.DIAMOND_SWORD; }
    private boolean isPickaxe(Material m) { return m == Material.WOODEN_PICKAXE || m == Material.STONE_PICKAXE || m == Material.IRON_PICKAXE || m == Material.DIAMOND_PICKAXE; }
    private boolean isAxe(Material m) { return m == Material.WOODEN_AXE || m == Material.STONE_AXE || m == Material.IRON_AXE || m == Material.DIAMOND_AXE; }

    private void setupScoreboard(Player player) {
        Scoreboard sb = Bukkit.getScoreboardManager().getNewScoreboard();
        Objective obj = sb.registerNewObjective("bedwars", "dummy", Component.text("§c§l起床战争"));
        obj.setDisplaySlot(DisplaySlot.SIDEBAR);
        obj.getScore("§c红队: §a✔").setScore(6);
        obj.getScore("§9蓝队: §a✔").setScore(5);
        obj.getScore("§f ").setScore(4);
        obj.getScore("§e击杀: 0").setScore(3);
        obj.getScore("§e最终击杀: 0").setScore(2);
        obj.getScore("§e破坏床: 0").setScore(1);
        obj.getScore("§7110120").setScore(0);
        player.setScoreboard(sb);
    }

    public void updateAllScoreboards() {
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (playerTeams.containsKey(p.getUniqueId())) {
                Scoreboard sb = p.getScoreboard();
                if (sb.getObjective("bedwars") != null) {
                    Objective obj = sb.getObjective("bedwars");
                    for (String entry : sb.getEntries())
                        if (entry.contains("红队:") || entry.contains("蓝队:") || entry.contains("击杀:") || entry.contains("最终击杀:") || entry.contains("破坏床:") || entry.contains("110120") || entry.equals("§f "))
                            sb.resetScores(entry);
                    obj.getScore("§c红队: " + (redBedAlive ? "§a✔" : "§c✘")).setScore(6);
                    obj.getScore("§9蓝队: " + (blueBedAlive ? "§a✔" : "§c✘")).setScore(5);
                    obj.getScore("§f ").setScore(4);
                    obj.getScore("§e击杀: " + kills.getOrDefault(p.getUniqueId(), 0)).setScore(3);
                    obj.getScore("§e最终击杀: " + finalKills.getOrDefault(p.getUniqueId(), 0)).setScore(2);
                    obj.getScore("§e破坏床: " + bedBreaks.getOrDefault(p.getUniqueId(), 0)).setScore(1);
                    obj.getScore("§7110120").setScore(0);
                }
            }
        }
    }

    private void spawnNPCs() {
        World w = Bukkit.getWorld("world");
        spawnVillager(w, BedWarsConfig.RED_SHOP, "§c物品商店", 0); spawnVillager(w, BedWarsConfig.RED_UPGRADE_SHOP, "§c团队增益", 180);
        spawnVillager(w, BedWarsConfig.BLUE_SHOP, "§9物品商店", 180); spawnVillager(w, BedWarsConfig.BLUE_UPGRADE_SHOP, "§9团队增益", 0);
    }
    private void spawnVillager(World w, Location loc, String name, float yaw) {
        Location spawnLoc = new Location(w, loc.getX(), loc.getY(), loc.getZ(), yaw, 0);
        org.bukkit.entity.Villager v = w.spawn(spawnLoc, org.bukkit.entity.Villager.class);
        v.setAI(false); v.setInvulnerable(true); v.setSilent(true);
        v.customName(Component.text(name)); v.setCustomNameVisible(true);
    }
    private void removeNPCs() {
        for (org.bukkit.entity.Entity e : Bukkit.getWorld("world").getEntities())
            if (e instanceof org.bukkit.entity.Villager v) { Location vl = v.getLocation(); if (vl.distance(BedWarsConfig.RED_SHOP) < 3 || vl.distance(BedWarsConfig.BLUE_SHOP) < 3 || vl.distance(BedWarsConfig.RED_UPGRADE_SHOP) < 3 || vl.distance(BedWarsConfig.BLUE_UPGRADE_SHOP) < 3) v.remove(); }
    }

    private void startResourceGeneration() {
        resourceTask = new BukkitRunnable() { int tick = 0;
            @Override public void run() {
                if (!running) { cancel(); return; }
                if (tick % 30 == 0) for (UUID id : alive) { Player p = Bukkit.getPlayer(id); if (p != null && p.getHealth() < 20) p.setHealth(Math.min(20, p.getHealth() + 1)); }
                double redMult = 1 + redResourceUpgrade * 0.5; double blueMult = 1 + blueResourceUpgrade * 0.5;
                if (tick % 40 == 0) for (int i = 0; i < 5; i++) { dropResource(BedWarsConfig.RED_GENERATOR, Material.IRON_INGOT); dropResource(BedWarsConfig.BLUE_GENERATOR, Material.IRON_INGOT); }
                if (tick % (int)(BedWarsConfig.GOLD_INTERVAL * 20 / redMult) == 0) dropResource(BedWarsConfig.RED_GENERATOR, Material.GOLD_INGOT);
                if (tick % (int)(BedWarsConfig.GOLD_INTERVAL * 20 / blueMult) == 0) dropResource(BedWarsConfig.BLUE_GENERATOR, Material.GOLD_INGOT);
                double emeraldMult = 1 + emeraldUpgradeLevel * 0.5;
                if (tick % (int)(BedWarsConfig.DIAMOND_INTERVAL * 20) == 0) { dropResource(BedWarsConfig.DIAMOND_1, Material.DIAMOND); dropResource(BedWarsConfig.DIAMOND_2, Material.DIAMOND); }
                if (tick % (int)(BedWarsConfig.EMERALD_INTERVAL * 20 / emeraldMult) == 0) { dropResource(BedWarsConfig.EMERALD_1, Material.EMERALD); dropResource(BedWarsConfig.EMERALD_2, Material.EMERALD); }
                if (redResourceUpgrade >= 3 && tick % (int)(BedWarsConfig.EMERALD_INTERVAL * 20 / redMult) == 0) dropResource(BedWarsConfig.RED_GENERATOR, Material.EMERALD);
                if (blueResourceUpgrade >= 3 && tick % (int)(BedWarsConfig.EMERALD_INTERVAL * 20 / blueMult) == 0) dropResource(BedWarsConfig.BLUE_GENERATOR, Material.EMERALD);
                if (tick == BedWarsConfig.EMERALD_UPGRADE_TIME_1 * 20) emeraldUpgradeLevel = 1; if (tick == BedWarsConfig.EMERALD_UPGRADE_TIME_2 * 20) emeraldUpgradeLevel = 2; tick++;
            }
        }.runTaskTimer(plugin, 0L, 1L);
    }
    private void dropResource(Location loc, Material mat) { loc.getWorld().dropItemNaturally(loc.clone().add(0, 1, 0), new ItemStack(mat)); }

    public Team getTeam(Player player) { return playerTeams.get(player.getUniqueId()); }
    public String getArmorTier(Player player) { return armorTier.getOrDefault(player.getUniqueId(), "none"); }
    public void setArmorTier(Player player, String tier) { armorTier.put(player.getUniqueId(), tier); applyArmor(player); }
    private void applyArmor(Player player) {
        String tier = armorTier.getOrDefault(player.getUniqueId(), "none");
        switch (tier) { case "chain" -> { player.getInventory().setLeggings(new ItemStack(Material.CHAINMAIL_LEGGINGS)); player.getInventory().setBoots(new ItemStack(Material.CHAINMAIL_BOOTS)); } case "iron" -> { player.getInventory().setLeggings(new ItemStack(Material.IRON_LEGGINGS)); player.getInventory().setBoots(new ItemStack(Material.IRON_BOOTS)); } case "diamond" -> { player.getInventory().setLeggings(new ItemStack(Material.DIAMOND_LEGGINGS)); player.getInventory().setBoots(new ItemStack(Material.DIAMOND_BOOTS)); } }
        applyUpgradeEnchants(player); player.updateInventory();
    }

    public String getPickaxeTier(Player player) { return pickaxeTier.getOrDefault(player.getUniqueId(), "none"); }
    public String getAxeTier(Player player) { return axeTier.getOrDefault(player.getUniqueId(), "none"); }
    public boolean hasShears(Player player) { return hasShears.getOrDefault(player.getUniqueId(), false); }
    public void setPickaxeTier(Player player, String tier) { pickaxeTier.put(player.getUniqueId(), tier); giveTool(player); }
    public void setAxeTier(Player player, String tier) { axeTier.put(player.getUniqueId(), tier); giveTool(player); }
    public void setShears(Player player) { hasShears.put(player.getUniqueId(), true); giveTool(player); }

    private void giveTool(Player player) {
        player.getInventory().remove(Material.WOODEN_PICKAXE); player.getInventory().remove(Material.STONE_PICKAXE); player.getInventory().remove(Material.IRON_PICKAXE); player.getInventory().remove(Material.DIAMOND_PICKAXE);
        player.getInventory().remove(Material.WOODEN_AXE); player.getInventory().remove(Material.STONE_AXE); player.getInventory().remove(Material.IRON_AXE); player.getInventory().remove(Material.DIAMOND_AXE); player.getInventory().remove(Material.SHEARS);
        switch (pickaxeTier.getOrDefault(player.getUniqueId(), "none")) { case "wood" -> player.getInventory().addItem(new ItemStack(Material.WOODEN_PICKAXE)); case "stone" -> player.getInventory().addItem(new ItemStack(Material.STONE_PICKAXE)); case "iron" -> player.getInventory().addItem(new ItemStack(Material.IRON_PICKAXE)); case "diamond" -> player.getInventory().addItem(new ItemStack(Material.DIAMOND_PICKAXE)); }
        switch (axeTier.getOrDefault(player.getUniqueId(), "none")) { case "wood" -> player.getInventory().addItem(new ItemStack(Material.WOODEN_AXE)); case "stone" -> player.getInventory().addItem(new ItemStack(Material.STONE_AXE)); case "iron" -> player.getInventory().addItem(new ItemStack(Material.IRON_AXE)); case "diamond" -> player.getInventory().addItem(new ItemStack(Material.DIAMOND_AXE)); }
        if (hasShears.getOrDefault(player.getUniqueId(), false)) player.getInventory().addItem(new ItemStack(Material.SHEARS)); applyUpgradeEnchants(player);
    }

    private void downgradeTools(Player player) {
        String pick = pickaxeTier.getOrDefault(player.getUniqueId(), "none"); if (pick.equals("diamond")) pickaxeTier.put(player.getUniqueId(), "iron"); else if (pick.equals("iron")) pickaxeTier.put(player.getUniqueId(), "stone"); else if (pick.equals("stone")) pickaxeTier.put(player.getUniqueId(), "wood");
        String axe = axeTier.getOrDefault(player.getUniqueId(), "none"); if (axe.equals("diamond")) axeTier.put(player.getUniqueId(), "iron"); else if (axe.equals("iron")) axeTier.put(player.getUniqueId(), "stone"); else if (axe.equals("stone")) axeTier.put(player.getUniqueId(), "wood");
    }

    public int getUpgradeLevel(Player player, String type) {
        Team team = playerTeams.get(player.getUniqueId());
        if (team == Team.RED) return switch (type) { case "sharpness" -> redSharpness; case "protection" -> redProtection; case "haste" -> redHaste; case "slow_falling" -> redSlowFalling; case "resource" -> redResourceUpgrade; default -> 0; };
        else return switch (type) { case "sharpness" -> blueSharpness; case "protection" -> blueProtection; case "haste" -> blueHaste; case "slow_falling" -> blueSlowFalling; case "resource" -> blueResourceUpgrade; default -> 0; };
    }

    public void setUpgrade(Player player, String type, int level) {
        Team team = playerTeams.get(player.getUniqueId());
        if (team == Team.RED) { switch (type) { case "sharpness" -> redSharpness = level; case "protection" -> redProtection = level; case "haste" -> redHaste = level; case "slow_falling" -> redSlowFalling = level; case "resource" -> redResourceUpgrade = level; } }
        else { switch (type) { case "sharpness" -> blueSharpness = level; case "protection" -> blueProtection = level; case "haste" -> blueHaste = level; case "slow_falling" -> blueSlowFalling = level; case "resource" -> blueResourceUpgrade = level; } }
        for (Player p : Bukkit.getOnlinePlayers()) if (playerTeams.get(p.getUniqueId()) == team) applyUpgradeEnchants(p);
    }

    public void onBedBreak(Location loc, Player breaker) {
        if (!running) return;
        if (loc.equals(BedWarsConfig.RED_BED_HEAD) || loc.equals(BedWarsConfig.RED_BED_FOOT)) { if (!redBedAlive) return; redBedAlive = false; bedBreaks.merge(breaker.getUniqueId(), 1, Integer::sum); Bukkit.broadcast(Component.text("红队的床被 " + breaker.getName() + " 摧毁了！", NamedTextColor.RED)); }
        else if (loc.equals(BedWarsConfig.BLUE_BED_HEAD) || loc.equals(BedWarsConfig.BLUE_BED_FOOT)) { if (!blueBedAlive) return; blueBedAlive = false; bedBreaks.merge(breaker.getUniqueId(), 1, Integer::sum); Bukkit.broadcast(Component.text("蓝队的床被 " + breaker.getName() + " 摧毁了！", NamedTextColor.BLUE)); }
        for (Player p : Bukkit.getOnlinePlayers()) p.playSound(p.getLocation(), Sound.ENTITY_ENDER_DRAGON_GROWL, 1.0f, 1.0f); updateAllScoreboards();
    }

    public void onPlayerDeath(Player player, Player killer) {
        UUID id = player.getUniqueId(); Team team = playerTeams.get(id); if (team == null) return;
        if (killer != null) {
            kills.merge(killer.getUniqueId(), 1, Integer::sum);
            String[] types = {"iron","gold","diamond","emerald"}; for (String type : types) { Material mat = BedWarsConfig.RESOURCE_MATERIALS.get(type); int count = 0; for (ItemStack item : player.getInventory().getContents()) if (item != null && item.getType() == mat) count += item.getAmount(); if (count > 0) { player.getInventory().remove(mat); killer.getInventory().addItem(new ItemStack(mat, count)); } }
            String killerName = killer.getName(); Team kt = playerTeams.get(killer.getUniqueId()); String kColor = kt == Team.RED ? "§c" : "§9"; String vColor = team == Team.RED ? "§c" : "§9";
            Bukkit.broadcast(Component.text(kColor + killerName + " §e击杀了 " + vColor + player.getName()));
            killer.playSound(killer.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1.0f, 1.0f); killer.playSound(killer.getLocation(), Sound.ENTITY_BAT_HURT, 1.0f, 1.0f); player.playSound(player.getLocation(), Sound.ENTITY_BAT_HURT, 1.0f, 1.0f);
        } else { Bukkit.broadcast(Component.text(player.getName() + " 掉入了虚空！", NamedTextColor.GRAY)); player.playSound(player.getLocation(), Sound.ENTITY_BAT_HURT, 1.0f, 1.0f); player.teleport(BedWarsConfig.LOBBY); }
        boolean bedAlive = team == Team.RED ? redBedAlive : blueBedAlive; downgradeTools(player);
        if (!bedAlive) { alive.remove(id); spectators.add(id); playerTeams.remove(id); player.setGameMode(GameMode.SPECTATOR); if (killer != null) finalKills.merge(killer.getUniqueId(), 1, Integer::sum); updateAllScoreboards(); checkWin(); return; }
        player.setGameMode(GameMode.SPECTATOR); startRespawnCountdown(player, team);
    }

    private void startRespawnCountdown(Player player, Team team) {
        new BukkitRunnable() { int count = BedWarsConfig.RESPAWN_TIME;
            @Override public void run() { if (!running || !gameStarted) { cancel(); return; } if (count <= 0) { player.setGameMode(GameMode.SURVIVAL); player.teleport(team == Team.RED ? BedWarsConfig.RED_SPAWN : BedWarsConfig.BLUE_SPAWN); player.getInventory().clear(); giveDefaultGear(player, team); applyArmor(player); giveTool(player); player.setInvulnerable(true); Bukkit.getScheduler().runTaskLater(plugin, () -> player.setInvulnerable(false), 20L * BedWarsConfig.INVINCIBILITY_TIME); updateAllScoreboards(); checkWin(); cancel(); return; } player.sendActionBar(Component.text("§c复活倒计时: " + count + " 秒")); count--; }
        }.runTaskTimer(plugin, 0L, 20L);
    }

    private void checkWin() { long ra = redPlayers.stream().filter(alive::contains).count(); long ba = bluePlayers.stream().filter(alive::contains).count(); if (ra == 0 && ba > 0) win(Team.BLUE); else if (ba == 0 && ra > 0) win(Team.RED); }

    private void win(Team winner) {
        running = false; if (resourceTask != null) resourceTask.cancel(); if (enchantTask != null) enchantTask.cancel();
        String tn = winner == Team.RED ? "红队" : "蓝队"; NamedTextColor c = winner == Team.RED ? NamedTextColor.RED : NamedTextColor.BLUE;
        Title title = Title.title(Component.text(tn + "获胜！", c), Component.empty(), Title.Times.of(Ticks.duration(10), Ticks.duration(40), Ticks.duration(10)));
        for (Player p : Bukkit.getOnlinePlayers()) p.showTitle(title); Bukkit.broadcast(Component.text(tn + "赢得了起床战争！", c));
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            for (org.bukkit.entity.Entity e : Bukkit.getWorld("world").getEntities()) if (e instanceof org.bukkit.entity.Item) e.remove();
            for (Location loc : placedBlocks) loc.getBlock().setType(Material.AIR); placedBlocks.clear(); removeNPCs();
            BlockData redFoot = Material.RED_BED.createBlockData(); ((org.bukkit.block.data.type.Bed) redFoot).setPart(org.bukkit.block.data.type.Bed.Part.FOOT); ((org.bukkit.block.data.type.Bed) redFoot).setFacing(org.bukkit.block.BlockFace.NORTH); BedWarsConfig.RED_BED_FOOT.getBlock().setBlockData(redFoot);
            BlockData redHead = Material.RED_BED.createBlockData(); ((org.bukkit.block.data.type.Bed) redHead).setPart(org.bukkit.block.data.type.Bed.Part.HEAD); ((org.bukkit.block.data.type.Bed) redHead).setFacing(org.bukkit.block.BlockFace.NORTH); BedWarsConfig.RED_BED_HEAD.getBlock().setBlockData(redHead);
            BlockData blueFoot = Material.BLUE_BED.createBlockData(); ((org.bukkit.block.data.type.Bed) blueFoot).setPart(org.bukkit.block.data.type.Bed.Part.FOOT); ((org.bukkit.block.data.type.Bed) blueFoot).setFacing(org.bukkit.block.BlockFace.SOUTH); BedWarsConfig.BLUE_BED_FOOT.getBlock().setBlockData(blueFoot);
            BlockData blueHead = Material.BLUE_BED.createBlockData(); ((org.bukkit.block.data.type.Bed) blueHead).setPart(org.bukkit.block.data.type.Bed.Part.HEAD); ((org.bukkit.block.data.type.Bed) blueHead).setFacing(org.bukkit.block.BlockFace.SOUTH); BedWarsConfig.BLUE_BED_HEAD.getBlock().setBlockData(blueHead);
            Bukkit.getWorld("world").setGameRule(GameRule.NATURAL_REGENERATION, true);
            for (Player p : Bukkit.getOnlinePlayers()) { p.setGameMode(GameMode.ADVENTURE); p.getInventory().clear(); p.teleport(BedWarsConfig.LOBBY); org.bukkit.scoreboard.Scoreboard sb = p.getScoreboard(); for (org.bukkit.scoreboard.Team t : sb.getTeams()) if (t.hasPlayer(p)) t.removePlayer(p); p.setScoreboard(Bukkit.getScoreboardManager().getMainScoreboard()); ItemStack pearl = new ItemStack(Material.ENDER_PEARL); ItemMeta pm = pearl.getItemMeta(); pm.displayName(Component.text("§a准备")); pearl.setItemMeta(pm); p.getInventory().setItem(0, pearl); ItemStack wool = new ItemStack(Material.WHITE_WOOL); ItemMeta wm = wool.getItemMeta(); wm.displayName(Component.text("§e选择队伍")); wool.setItemMeta(wm); p.getInventory().setItem(1, wool); }
            readyPlayers.clear(); gameStarted = false;
        }, 20L * 5);
    }

    public boolean isBedAlive(Team team) { return team == Team.RED ? redBedAlive : blueBedAlive; }
    public boolean isGameStarted() { return gameStarted; }
    public BedWarsShop getShop() { return shop; }
}