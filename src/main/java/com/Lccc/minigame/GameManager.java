package com.Lccc.minigame;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import java.util.*;

public class GameManager {

    private final Map<Integer, GameInfo> gameBySlot = new HashMap<>();
    private final Map<String, GameInfo> gameByName = new HashMap<>();
    private final Set<UUID> hosts = new HashSet<>();

    private final Map<Integer, GameInfo> newGames = new HashMap<>();

    public GameManager() {
        registerGames();
        registerNewGames();
    }

    private void registerGames() {
        // 第0行
        addGame("竞速跑酷", Material.RED_WOOL, "§c竞速跑酷", 0);
        addGame("TNT Run", Material.YELLOW_WOOL, "§eTNT Run", 2);
        addGame("随机PVP", Material.GREEN_WOOL, "§a随机PVP", 4);
        addGame("方块躲猫猫", Material.BLUE_WOOL, "§9方块躲猫猫", 6);
        addGame("烧火棍", Material.PINK_WOOL, "§d烧火棍", 8);

        // 第2行
        addGame("谁是预言家", Material.PURPLE_WOOL, "§5谁是预言家", 19);
        addGame("起床战争", Material.BROWN_WOOL, "§6起床战争", 21);
        addGame("掘一死战", Material.WHITE_WOOL, "§f掘一死战", 23);
        addGame("一发入魂", Material.CYAN_WOOL, "§b一发入魂", 25);

        // 已配置坐标
        getGameByName("方块躲猫猫").setLobbyLocation(new Location(Bukkit.getWorld("world"), 1007, -29, 988));
        getGameByName("TNT Run").setLobbyLocation(new Location(Bukkit.getWorld("world"), 3014, 14, 3006));
        getGameByName("起床战争").setLobbyLocation(new Location(Bukkit.getWorld("world"), 5065, 138, 5094));
        getGameByName("竞速跑酷").setLobbyLocation(new Location(Bukkit.getWorld("world"), 7015, 75, 7004));
        getGameByName("烧火棍").setLobbyLocation(new Location(Bukkit.getWorld("world"), -687, 161, -756));
        getGameByName("掘一死战").setLobbyLocation(new Location(Bukkit.getWorld("world"), -1989, 95, -1931));
        getGameByName("一发入魂").setLobbyLocation(new Location(Bukkit.getWorld("world"), 2424, 181, 2377));
        getGameByName("谁是预言家").setLobbyLocation(new Location(Bukkit.getWorld("world"), 3229, 40, 3231));
        getGameByName("随机PVP").setLobbyLocation(new Location(Bukkit.getWorld("world"), 1479, 137, 1525));
    }

    private void registerNewGames() {
        newGames.put(0, new GameInfo("幸运之柱", Material.OAK_LOG, "§6幸运之柱", 0));
        newGames.put(2, new GameInfo("战桥", Material.DIAMOND_HORSE_ARMOR, "§3战桥", 2));
        newGames.put(4, new GameInfo("烫手山芋", Material.BAKED_POTATO, "§e烫手山芋", 4));
        newGames.put(6, new GameInfo("天空栈桥", Material.LIGHT_BLUE_STAINED_GLASS, "§b天空栈桥", 6));
        newGames.put(8, new GameInfo("躲避天灾", Material.TNT, "§c躲避天灾", 8));
    }

    private void addGame(String name, Material material, String displayName, int slot) {
        GameInfo info = new GameInfo(name, material, displayName, slot);
        gameBySlot.put(slot, info);
        gameByName.put(name, info);
    }

    public GameInfo getGameBySlot(int slot) {
        GameInfo game = gameBySlot.get(slot);
        if (game == null) game = newGames.get(slot);
        return game;
    }

    public GameInfo getGameByName(String name) {
        GameInfo game = gameByName.get(name);
        if (game == null) {
            for (GameInfo g : newGames.values()) {
                if (g.getName().equals(name)) return g;
            }
        }
        return game;
    }

    public Collection<GameInfo> getAllGames() {
        return gameBySlot.values();
    }

    public Map<Integer, GameInfo> getNewGames() {
        return newGames;
    }

    public boolean isHost(Player player) {
        return hosts.contains(player.getUniqueId());
    }

    public void addHost(Player player) {
        hosts.add(player.getUniqueId());
    }

    public void removeHost(Player player) {
        hosts.remove(player.getUniqueId());
    }

    public Set<UUID> getHosts() {
        return hosts;
    }
}