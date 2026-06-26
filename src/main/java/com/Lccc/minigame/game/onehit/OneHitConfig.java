package com.Lccc.minigame.game.onehit;

import org.bukkit.Bukkit;
import org.bukkit.Location;

public class OneHitConfig {

    public static final Location LOBBY = new Location(Bukkit.getWorld("world"), 2424, 181, 2377);

    public static final Location[] SPAWNS = {
            new Location(Bukkit.getWorld("world"), 2427, 151, 2379),
            new Location(Bukkit.getWorld("world"), 2445, 148, 2359),
            new Location(Bukkit.getWorld("world"), 2439, 144, 2375),
            new Location(Bukkit.getWorld("world"), 2443, 143, 2397),
            new Location(Bukkit.getWorld("world"), 2443, 149, 2392),
            new Location(Bukkit.getWorld("world"), 2408, 144, 2395),
            new Location(Bukkit.getWorld("world"), 2404, 143, 2381),
            new Location(Bukkit.getWorld("world"), 2423, 143, 2377)
    };

    public static final int ARROW_COOLDOWN = 30; // 秒
    public static final int START_COUNTDOWN = 3;
    public static final int READY_COUNTDOWN = 10;
}