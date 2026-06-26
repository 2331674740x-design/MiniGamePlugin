package com.Lccc.minigame.game.prophet;

import org.bukkit.Bukkit;
import org.bukkit.Location;

public class ProphetConfig {

    public static final Location LOBBY = new Location(Bukkit.getWorld("world"), 3229, 40, 3231);

    // 房间传送坐标（索引0~7对应房间1~8）
    public static final Location[] ROOMS = {
            new Location(Bukkit.getWorld("world"), 3264, 46, 3261), // 1红
            new Location(Bukkit.getWorld("world"), 3244, 46, 3261), // 2蓝
            new Location(Bukkit.getWorld("world"), 3224, 46, 3260), // 3黄
            new Location(Bukkit.getWorld("world"), 3204, 46, 3260), // 4绿
            new Location(Bukkit.getWorld("world"), 3202, 46, 3210), // 5浅蓝
            new Location(Bukkit.getWorld("world"), 3221, 46, 3211), // 6粉
            new Location(Bukkit.getWorld("world"), 3240, 46, 3211), // 7棕
            new Location(Bukkit.getWorld("world"), 3261, 46, 3212)  // 8紫
    };

    // 大厅站位（索引对应房间号-1）
    public static final Location[] STANDS = {
            new Location(Bukkit.getWorld("world"), 3237, 40, 3236), // 1
            new Location(Bukkit.getWorld("world"), 3233, 40, 3236), // 2
            new Location(Bukkit.getWorld("world"), 3229, 40, 3236), // 3
            new Location(Bukkit.getWorld("world"), 3225, 40, 3236), // 4
            new Location(Bukkit.getWorld("world"), 3225, 40, 3229), // 5
            new Location(Bukkit.getWorld("world"), 3229, 40, 3229), // 6
            new Location(Bukkit.getWorld("world"), 3233, 40, 3229), // 7
            new Location(Bukkit.getWorld("world"), 3237, 40, 3229)  // 8
    };

    public static final int DISCUSS_TIME = 300; // 5分钟
    public static final int VOTE_TIME = 60;     // 1分钟
    public static final int NIGHT_TIME = 180;   // 3分钟
    public static final int READY_COUNTDOWN = 10;
    public static final int FIRST_NIGHT_TIME = 60;
}