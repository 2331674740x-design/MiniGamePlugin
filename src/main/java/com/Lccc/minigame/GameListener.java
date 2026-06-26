package com.Lccc.minigame;

import com.Lccc.minigame.game.hideandseek.HideAndSeekGame;
import com.Lccc.minigame.game.tntrun.TNTRunGame;
import com.Lccc.minigame.game.bedwars.BedWarsGame;
import com.Lccc.minigame.game.parkour.ParkourGame;
import com.Lccc.minigame.game.firestick.FireStickGame;
import com.Lccc.minigame.game.spleef.SpleefGame;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerRespawnEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scoreboard.Team;
import com.Lccc.minigame.game.randompvp.RandomPVPGame;
import com.Lccc.minigame.game.onehit.OneHitGame;
import com.Lccc.minigame.game.prophet.ProphetGame;

public class GameListener implements Listener {

    private final GameManager gameManager;
    private final GameGUI gameGUI;
    private HideAndSeekGame hideAndSeekGame;
    private TNTRunGame tntRunGame;
    private BedWarsGame bedWarsGame;
    private ParkourGame parkourGame;
    private FireStickGame fireStickGame;
    private SpleefGame spleefGame;
    private RandomPVPGame randomPVPGame;
    private OneHitGame oneHitGame;
    private ProphetGame prophetGame;

    public GameListener(GameManager gameManager, GameGUI gameGUI) {
        this.gameManager = gameManager;
        this.gameGUI = gameGUI;
    }

    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        giveCompass(player);
    }

    @EventHandler
    public void onPlayerRespawn(PlayerRespawnEvent event) {
        Player player = event.getPlayer();
        if (!hasCompass(player)) {
            giveCompass(player);
        }
    }

    @EventHandler
    public void onCompassRightClick(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_AIR && event.getAction() != Action.RIGHT_CLICK_BLOCK) return;

        Player player = event.getPlayer();
        ItemStack item = event.getItem();

        if (item == null || item.getType() != Material.COMPASS) return;
        if (!item.hasItemMeta()) return;

        ItemMeta meta = item.getItemMeta();
        if (!meta.hasDisplayName()) return;
        if (!meta.displayName().equals(Component.text("§6游戏菜单"))) return;

        event.setCancelled(true);
        gameGUI.openPage1(player);
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player player)) return;

        Component title = event.getView().title();
        boolean isPage1 = title.equals(Component.text("小游戏选择"));
        boolean isPage2 = title.equals(Component.text("小游戏选择 - 第2页"));
        if (!isPage1 && !isPage2) return;

        event.setCancelled(true);

        int slot = event.getRawSlot();
        if (slot >= event.getInventory().getSize()) return;

        // 翻页处理
        if (isPage1 && slot == 26) {
            gameGUI.openPage2(player);
            return;
        }
        if (isPage2 && slot == 18) {
            gameGUI.openPage1(player);
            return;
        }
        // 第二页未开发的游戏提示
        if (isPage2) {
            player.sendMessage(Component.text("正在制作中，敬请期待", NamedTextColor.GOLD));
            return;
        }
        GameInfo game = gameManager.getGameBySlot(slot);
        if (game == null) return;

        if (!gameManager.isHost(player)) {
            player.sendMessage(Component.text("不可操作", NamedTextColor.RED));
            return;
        }

        if (game.getLobbyLocation() == null) {
            player.sendMessage(Component.text("该游戏大厅尚未配置！", NamedTextColor.RED));
            player.closeInventory();
            return;
        }

        // 躲猫猫
        if (game.getName().equals("方块躲猫猫")) {
            if (hideAndSeekGame != null && hideAndSeekGame.isRunning()) hideAndSeekGame.end();
            hideAndSeekGame = new HideAndSeekGame(JavaPlugin.getProvidingPlugin(MiniGamePlugin.class));
            Location loc = game.getLobbyLocation();
            for (Player p : Bukkit.getOnlinePlayers()) {
                clearInventoryExceptSpecial(p); p.teleport(loc); p.setRespawnLocation(loc, true); removeCompass(p); removeBed(p);
                ItemStack eye = new ItemStack(Material.ENDER_EYE); ItemMeta eyeMeta = eye.getItemMeta(); eyeMeta.displayName(Component.text("§5开始游戏")); eye.setItemMeta(eyeMeta); p.getInventory().setItem(0, eye);
            }
            player.sendMessage(Component.text("所有玩家已传送到 " + game.getDisplayName(), NamedTextColor.GREEN));
            player.closeInventory(); return;
        }

        // TNT Run
        if (game.getName().equals("TNT Run")) {
            if (tntRunGame != null && tntRunGame.isRunning()) tntRunGame.end();
            tntRunGame = new TNTRunGame(JavaPlugin.getProvidingPlugin(MiniGamePlugin.class));
            Location loc = game.getLobbyLocation();
            for (Player p : Bukkit.getOnlinePlayers()) { clearInventoryExceptSpecial(p); p.teleport(loc); p.setRespawnLocation(loc, true); removeCompass(p); removeBed(p); }
            tntRunGame.start();
            player.sendMessage(Component.text("所有玩家已传送到 " + game.getDisplayName(), NamedTextColor.GREEN));
            player.closeInventory(); return;
        }

        // 起床战争
        if (game.getName().equals("起床战争")) {
            if (bedWarsGame != null && bedWarsGame.isRunning()) bedWarsGame.end();
            bedWarsGame = new BedWarsGame(JavaPlugin.getProvidingPlugin(MiniGamePlugin.class));
            Location loc = game.getLobbyLocation();
            for (Player p : Bukkit.getOnlinePlayers()) { clearInventoryExceptSpecial(p); p.teleport(loc); p.setRespawnLocation(loc, true); removeCompass(p); removeBed(p); }
            bedWarsGame.start();
            player.sendMessage(Component.text("所有玩家已传送到 " + game.getDisplayName(), NamedTextColor.GREEN));
            player.closeInventory(); return;
        }

        // 竞速跑酷
        if (game.getName().equals("竞速跑酷")) {
            if (parkourGame != null && parkourGame.isRunning()) parkourGame.end();
            parkourGame = new ParkourGame(JavaPlugin.getProvidingPlugin(MiniGamePlugin.class));
            Location loc = game.getLobbyLocation();
            for (Player p : Bukkit.getOnlinePlayers()) { clearInventoryExceptSpecial(p); p.teleport(loc); p.setRespawnLocation(loc, true); removeCompass(p); removeBed(p); }
            parkourGame.start();
            player.sendMessage(Component.text("所有玩家已传送到 " + game.getDisplayName(), NamedTextColor.GREEN));
            player.closeInventory(); return;
        }

        // 烧火棍
        if (game.getName().equals("烧火棍")) {
            if (fireStickGame != null && fireStickGame.isRunning()) fireStickGame.end();
            fireStickGame = new FireStickGame(JavaPlugin.getProvidingPlugin(MiniGamePlugin.class));
            Location loc = game.getLobbyLocation();
            for (Player p : Bukkit.getOnlinePlayers()) { clearInventoryExceptSpecial(p); p.teleport(loc); p.setRespawnLocation(loc, true); removeCompass(p); removeBed(p); }
            fireStickGame.start();
            player.sendMessage(Component.text("所有玩家已传送到 " + game.getDisplayName(), NamedTextColor.GREEN));
            player.closeInventory(); return;
        }

        // 掘一死战
        if (game.getName().equals("掘一死战")) {
            if (spleefGame != null && spleefGame.isRunning()) spleefGame.end();
            spleefGame = new SpleefGame(JavaPlugin.getProvidingPlugin(MiniGamePlugin.class));
            Location loc = game.getLobbyLocation();
            for (Player p : Bukkit.getOnlinePlayers()) { clearInventoryExceptSpecial(p); p.teleport(loc); p.setRespawnLocation(loc, true); removeCompass(p); removeBed(p); }
            spleefGame.start();
            player.sendMessage(Component.text("所有玩家已传送到 " + game.getDisplayName(), NamedTextColor.GREEN));
            player.closeInventory(); return;
        }
        // 随机PVP
        if (game.getName().equals("随机PVP")) {
            if (randomPVPGame != null && randomPVPGame.isRunning()) {
                randomPVPGame.end();
            }
            randomPVPGame = new RandomPVPGame(JavaPlugin.getProvidingPlugin(MiniGamePlugin.class));

            Location loc = game.getLobbyLocation();
            for (Player p : Bukkit.getOnlinePlayers()) {
                clearInventoryExceptSpecial(p);
                p.teleport(loc);
                p.setRespawnLocation(loc, true);
                removeCompass(p);
                removeBed(p);
            }
            randomPVPGame.start();
            player.sendMessage(Component.text("所有玩家已传送到 " + game.getDisplayName(), NamedTextColor.GREEN));
            player.closeInventory();
            return;
        }
        // 一发入魂
        if (game.getName().equals("一发入魂")) {
            if (oneHitGame != null && oneHitGame.isRunning()) {
                oneHitGame.end();
            }
            oneHitGame = new OneHitGame(JavaPlugin.getProvidingPlugin(MiniGamePlugin.class));

            Location loc = game.getLobbyLocation();
            for (Player p : Bukkit.getOnlinePlayers()) {
                clearInventoryExceptSpecial(p);
                p.teleport(loc);
                p.setRespawnLocation(loc, true);
                removeCompass(p);
                removeBed(p);
            }
            oneHitGame.start();
            player.sendMessage(Component.text("所有玩家已传送到 " + game.getDisplayName(), NamedTextColor.GREEN));
            player.closeInventory();
            return;
        }
        // 谁是预言家
        if (game.getName().equals("谁是预言家")) {
            if (prophetGame != null && prophetGame.isRunning()) {
                prophetGame.end();
            }
            prophetGame = new ProphetGame(JavaPlugin.getProvidingPlugin(MiniGamePlugin.class));

            Location loc = game.getLobbyLocation();
            for (Player p : Bukkit.getOnlinePlayers()) {
                clearInventoryExceptSpecial(p);
                p.teleport(loc);
                p.setRespawnLocation(loc, true);
                removeCompass(p);
                removeBed(p);
            }
            prophetGame.start();
            player.sendMessage(Component.text("所有玩家已传送到 " + game.getDisplayName(), NamedTextColor.GREEN));
            player.closeInventory();
            return;
        }

        // 其他游戏
        Location loc = game.getLobbyLocation();
        for (Player p : Bukkit.getOnlinePlayers()) { clearInventoryExceptSpecial(p); p.teleport(loc); p.setRespawnLocation(loc, true); removeCompass(p); giveBed(p); }
        player.sendMessage(Component.text("所有玩家已传送到 " + game.getDisplayName(), NamedTextColor.GREEN));
        player.closeInventory();
    }

    @EventHandler
    public void onEnderEyeClick(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_AIR && event.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        Player player = event.getPlayer(); ItemStack item = event.getItem();
        if (item == null || item.getType() != Material.ENDER_EYE) return;
        if (!item.hasItemMeta()) return;
        ItemMeta meta = item.getItemMeta();
        if (!meta.hasDisplayName()) return;
        if (!meta.displayName().equals(Component.text("§5开始游戏"))) return;
        event.setCancelled(true);
        if (!gameManager.isHost(player)) { player.sendMessage(Component.text("不可操作", NamedTextColor.RED)); return; }
        boolean allReady = true;
        for (Player p : Bukkit.getOnlinePlayers()) { if (!isInTeam(p, "hunter") && !isInTeam(p, "hide")) { allReady = false; break; } }
        if (!allReady) { player.sendMessage(Component.text("还有玩家未准备！", NamedTextColor.RED)); return; }
        if (hideAndSeekGame != null && hideAndSeekGame.isRunning()) { player.sendMessage(Component.text("游戏已在运行中！", NamedTextColor.RED)); return; }
        if (hideAndSeekGame == null) hideAndSeekGame = new HideAndSeekGame(JavaPlugin.getProvidingPlugin(MiniGamePlugin.class));
        for (Player p : Bukkit.getOnlinePlayers()) p.getInventory().clear();
        hideAndSeekGame.start();
    }

    @EventHandler
    public void onBedRightClick(PlayerInteractEvent event) {
        if (event.getAction() != Action.RIGHT_CLICK_AIR && event.getAction() != Action.RIGHT_CLICK_BLOCK) return;
        Player player = event.getPlayer(); ItemStack item = event.getItem();
        if (item == null || item.getType() != Material.RED_BED) return;
        if (!item.hasItemMeta()) return;
        ItemMeta meta = item.getItemMeta();
        if (!meta.hasDisplayName()) return;
        if (!meta.displayName().equals(Component.text("§a返回大厅"))) return;
        event.setCancelled(true);
        if (!gameManager.isHost(player)) { player.sendMessage(Component.text("不可操作", NamedTextColor.RED)); return; }
        returnAllPlayersToLobby();
        if (prophetGame != null && prophetGame.isRunning()) {
            prophetGame.end();
        }
    }

    @EventHandler
    public void onPlayerDeath(PlayerDeathEvent event) {
        Player player = event.getPlayer(); Location deathLocation = player.getLocation();
        event.getDrops().clear();
        Bukkit.getScheduler().runTaskLater(JavaPlugin.getProvidingPlugin(MiniGamePlugin.class), () -> { player.setGameMode(org.bukkit.GameMode.SPECTATOR); player.teleport(deathLocation); }, 1L);
    }
    public void skipDiscussion() {
        if (prophetGame != null && prophetGame.isRunning()) {
            prophetGame.skipDiscussion();
        }
    }

    public void castVote(Player player, String target) {
        if (prophetGame != null && prophetGame.isRunning()) {
            prophetGame.castVote(player, target);
        }
    }

    public void curseTarget(Player player, String target) {
        if (prophetGame != null && prophetGame.isRunning()) {
            prophetGame.curseTarget(player, target);
        }
    }

    public void returnAllPlayersToLobby() {
        if (hideAndSeekGame != null && hideAndSeekGame.isRunning()) hideAndSeekGame.end();
        if (tntRunGame != null && tntRunGame.isRunning()) tntRunGame.end();
        if (bedWarsGame != null && bedWarsGame.isRunning()) bedWarsGame.end();
        if (parkourGame != null && parkourGame.isRunning()) parkourGame.end();
        if (fireStickGame != null && fireStickGame.isRunning()) fireStickGame.end();
        if (spleefGame != null && spleefGame.isRunning()) spleefGame.end();
        if (randomPVPGame != null && randomPVPGame.isRunning()) {
            randomPVPGame.end();
        }
        if (oneHitGame != null && oneHitGame.isRunning()) {
            oneHitGame.end();
        }

        Location mainLobby = new Location(Bukkit.getWorld("world"), 11, -59, -19);
        for (Player p : Bukkit.getOnlinePlayers()) {
            org.bukkit.scoreboard.Scoreboard sb = p.getScoreboard();
            for (Team team : sb.getTeams()) if (team.hasPlayer(p)) team.removePlayer(p);
            p.setScoreboard(Bukkit.getScoreboardManager().getMainScoreboard());
            for (org.bukkit.potion.PotionEffect effect : p.getActivePotionEffects()) p.removePotionEffect(effect.getType());
            p.setGameMode(org.bukkit.GameMode.ADVENTURE); p.getInventory().clear();
            p.setFoodLevel(20); p.setHealth(20);
            p.teleport(mainLobby); p.setRespawnLocation(mainLobby, true);
            giveCompass(p);
        }
    }

    private boolean isInTeam(Player player, String teamName) {
        org.bukkit.scoreboard.Scoreboard sb = player.getScoreboard();
        Team team = sb.getTeam(teamName);
        return team != null && team.hasPlayer(player);
    }

    private void clearInventoryExceptSpecial(Player player) {
        PlayerInventory inv = player.getInventory();
        ItemStack compass = null, bed = null;
        for (int i = 0; i < 36; i++) { ItemStack item = inv.getItem(i); if (item != null && item.getType() == Material.COMPASS) compass = item.clone(); if (item != null && item.getType() == Material.RED_BED) bed = item.clone(); }
        inv.clear();
        if (compass != null) inv.setItem(0, compass);
        if (bed != null) inv.setItem(8, bed);
    }

    private void giveCompass(Player player) {
        removeBed(player);
        ItemStack compass = new ItemStack(Material.COMPASS); ItemMeta meta = compass.getItemMeta(); meta.displayName(Component.text("§6游戏菜单")); compass.setItemMeta(meta);
        PlayerInventory inv = player.getInventory(); inv.setItem(0, compass);
    }

    private void removeCompass(Player player) { PlayerInventory inv = player.getInventory(); ItemStack firstSlot = inv.getItem(0); if (firstSlot != null && firstSlot.getType() == Material.COMPASS) inv.setItem(0, null); }
    private boolean hasCompass(Player player) { ItemStack firstSlot = player.getInventory().getItem(0); return firstSlot != null && firstSlot.getType() == Material.COMPASS; }

    private void giveBed(Player player) {
        ItemStack bed = new ItemStack(Material.RED_BED); ItemMeta meta = bed.getItemMeta(); meta.displayName(Component.text("§a返回大厅")); bed.setItemMeta(meta);
        PlayerInventory inv = player.getInventory(); inv.setItem(8, bed);
    }

    private void removeBed(Player player) { PlayerInventory inv = player.getInventory(); ItemStack lastSlot = inv.getItem(8); if (lastSlot != null && lastSlot.getType() == Material.RED_BED) inv.setItem(8, null); }
}