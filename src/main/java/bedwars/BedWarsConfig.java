package com.Lccc.minigame.game.bedwars;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import java.util.Map;

public class BedWarsConfig {

    public static final Location LOBBY = new Location(Bukkit.getWorld("world"), 5065, 138, 5094);

    public static final Location RED_SPAWN = new Location(Bukkit.getWorld("world"), 5065.5, 92, 5024.5);
    public static final Location RED_BED_HEAD = new Location(Bukkit.getWorld("world"), 5065, 92, 5034);
    public static final Location RED_BED_FOOT = new Location(Bukkit.getWorld("world"), 5065, 92, 5035);
    public static final Location RED_GENERATOR = new Location(Bukkit.getWorld("world"), 5065, 91, 5019);
    public static final Location RED_SHOP = new Location(Bukkit.getWorld("world"), 5071, 92, 5023);
    public static final Location RED_UPGRADE_SHOP = new Location(Bukkit.getWorld("world"), 5059, 92, 5023);

    public static final Location BLUE_SPAWN = new Location(Bukkit.getWorld("world"), 5065, 92, 5164);
    public static final Location BLUE_BED_HEAD = new Location(Bukkit.getWorld("world"), 5065, 92, 5154);
    public static final Location BLUE_BED_FOOT = new Location(Bukkit.getWorld("world"), 5065, 92, 5153);
    public static final Location BLUE_GENERATOR = new Location(Bukkit.getWorld("world"), 5065, 91, 5169);
    public static final Location BLUE_SHOP = new Location(Bukkit.getWorld("world"), 5059, 92, 5165);
    public static final Location BLUE_UPGRADE_SHOP = new Location(Bukkit.getWorld("world"), 5071, 92, 5165);

    public static final Location DIAMOND_1 = new Location(Bukkit.getWorld("world"), 5103, 96, 5085);
    public static final Location DIAMOND_2 = new Location(Bukkit.getWorld("world"), 5027, 96, 5104);
    public static final Location EMERALD_1 = new Location(Bukkit.getWorld("world"), 5065, 97, 5106);
    public static final Location EMERALD_2 = new Location(Bukkit.getWorld("world"), 5065, 97, 5082);

    public static final double GOLD_INTERVAL = 6.0;
    public static final double DIAMOND_INTERVAL = 30.0;
    public static final double EMERALD_INTERVAL = 60.0;

    public static final int RESPAWN_TIME = 5;
    public static final int INVINCIBILITY_TIME = 2;
    public static final int VOID_Y = 30;

    public static final int EMERALD_UPGRADE_TIME_1 = 180;
    public static final int EMERALD_UPGRADE_TIME_2 = 300;

    public static final Map<String, Material> RESOURCE_MATERIALS = Map.of(
            "iron", Material.IRON_INGOT, "gold", Material.GOLD_INGOT,
            "diamond", Material.DIAMOND, "emerald", Material.EMERALD
    );
}