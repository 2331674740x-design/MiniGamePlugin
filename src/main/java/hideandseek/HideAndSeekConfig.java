package com.Lccc.minigame.game.hideandseek;

import org.bukkit.Bukkit;
import org.bukkit.Location;

public class HideAndSeekConfig {

    public static final Location LOBBY = new Location(Bukkit.getWorld("world"), 1007, -29, 988);
    public static final Location HUNTER_BOX = new Location(Bukkit.getWorld("world"), 2050, -17, 1925);
    public static final Location GAME_SPAWN = new Location(Bukkit.getWorld("world"), 2056, -20, 1969);

    public static final int PREPARE_TIME = 60;
    public static final int GAME_TIME = 600;
    public static final int MORPH_COOLDOWN = 180;
    public static final int TAUNT_COOLDOWN = 120;

    public static final String HUNTER_TEAM = "hunter";
    public static final String HIDE_TEAM = "hide";
}