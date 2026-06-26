package com.Lccc.minigame.game.parkour;

import org.bukkit.Bukkit;
import org.bukkit.Location;

public class ParkourConfig {

    public static final Location LOBBY = new Location(Bukkit.getWorld("world"), 7015, 75, 7004);

    public static final Location[] START_BLOCKS = {
            new Location(Bukkit.getWorld("world"), 7000, 75, 7004),
            new Location(Bukkit.getWorld("world"), 6999, 75, 7004),
            new Location(Bukkit.getWorld("world"), 7000, 75, 7003),
            new Location(Bukkit.getWorld("world"), 6999, 75, 7003)
    };

    public static final Location[] END_BLOCKS = {
            new Location(Bukkit.getWorld("world"), 6999, 152, 6978),
            new Location(Bukkit.getWorld("world"), 7000, 152, 6978),
            new Location(Bukkit.getWorld("world"), 6999, 152, 6979),
            new Location(Bukkit.getWorld("world"), 7000, 152, 6979)
    };

    public static final Location[] CHECKPOINTS = {
            new Location(Bukkit.getWorld("world"), 6988, 88, 6969),
            new Location(Bukkit.getWorld("world"), 6995, 87, 6969),
            new Location(Bukkit.getWorld("world"), 7010, 92, 6995),
            new Location(Bukkit.getWorld("world"), 6980, 94, 6985),
            new Location(Bukkit.getWorld("world"), 6998, 99, 6998),
            new Location(Bukkit.getWorld("world"), 7008, 99, 6961),
            new Location(Bukkit.getWorld("world"), 7005, 121, 6977),
            new Location(Bukkit.getWorld("world"), 7023, 102, 6985),
            new Location(Bukkit.getWorld("world"), 7022, 104, 6991),
            new Location(Bukkit.getWorld("world"), 6998, 107, 7006),
            new Location(Bukkit.getWorld("world"), 6984, 110, 6995),
            new Location(Bukkit.getWorld("world"), 7022, 118, 6983),
            new Location(Bukkit.getWorld("world"), 6990, 131, 6986),
            new Location(Bukkit.getWorld("world"), 6994, 130, 6996),  // 新检查点
            new Location(Bukkit.getWorld("world"), 6998, 139, 6973),
            new Location(Bukkit.getWorld("world"), 7010, 139, 6980),
            new Location(Bukkit.getWorld("world"), 7011, 139, 6980),
            new Location(Bukkit.getWorld("world"), 7009, 138, 6995),
            new Location(Bukkit.getWorld("world"), 6980, 127, 6989),
            new Location(Bukkit.getWorld("world"), 6997, 137, 6965),
            new Location(Bukkit.getWorld("world"), 7018, 139, 6973),
            new Location(Bukkit.getWorld("world"), 6996, 140, 7004),
            new Location(Bukkit.getWorld("world"), 6978, 143, 6990),
            new Location(Bukkit.getWorld("world"), 7002, 146, 6960)
    };

    // 传送入口1: 3x3范围
    public static final int TELEPORT1_X1 = 6991, TELEPORT1_X2 = 6993;
    public static final int TELEPORT1_Z1 = 7001, TELEPORT1_Z2 = 7003;
    public static final int TELEPORT1_Y = 125;

    public static final Location[] TELEPORT1_DEST = {
            new Location(Bukkit.getWorld("world"), 6994, 130, 6996),
            new Location(Bukkit.getWorld("world"), 6995, 130, 6996),
            new Location(Bukkit.getWorld("world"), 6994, 130, 6995),
            new Location(Bukkit.getWorld("world"), 6995, 130, 6995)
    };

    // 传送入口2: 3x3范围
    public static final int TELEPORT2_X1 = 6998, TELEPORT2_X2 = 7000;
    public static final int TELEPORT2_Z1 = 6976, TELEPORT2_Z2 = 6978;
    public static final int TELEPORT2_Y = 142;

    public static final Location[] TELEPORT2_DEST = {
            new Location(Bukkit.getWorld("world"), 6983, 136, 6993),
            new Location(Bukkit.getWorld("world"), 6983, 136, 6994),
            new Location(Bukkit.getWorld("world"), 6982, 136, 6993),
            new Location(Bukkit.getWorld("world"), 6982, 136, 6994)
    };
}