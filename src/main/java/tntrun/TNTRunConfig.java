package com.Lccc.minigame.game.tntrun;

import org.bukkit.Bukkit;
import org.bukkit.Location;

public class TNTRunConfig {

    public static final Location LOBBY = new Location(Bukkit.getWorld("world"), 3014, 14, 3006);

    public static final int CENTER_X = 3014;
    public static final int CENTER_Z = 2983;

    // 每层: {沙子Y, TNT Y, 半径}
    public static final int[][] LAYERS = {
            {-1, -2, 10},
            {-16, -17, 22},
            {-30, -31, 22},
            {-46, -47, 22}
    };

    public static final int ELIMINATION_Y = -70;
    public static final double DISAPPEAR_DELAY = 0.2;
    public static final int START_COUNTDOWN = 3;
    public static final int READY_COUNTDOWN = 10;
}