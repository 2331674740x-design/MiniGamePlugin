package com.Lccc.minigame.game.firestick;

import org.bukkit.Bukkit;
import org.bukkit.Location;

public class FireStickConfig {

    public static final Location LOBBY = new Location(Bukkit.getWorld("world"), -687, 161, -756);
    public static final Location SPAWN = new Location(Bukkit.getWorld("world"), -972, 72, -874);
    public static final int VOID_Y = 30;
    public static final int DOUBLE_JUMP_COOLDOWN = 7; // 秒
    public static final double DOUBLE_JUMP_HEIGHT = 4.0;
    public static final double KNOCKBACK_DISTANCE = 10.0;
    public static final int READY_COUNTDOWN = 10;
}