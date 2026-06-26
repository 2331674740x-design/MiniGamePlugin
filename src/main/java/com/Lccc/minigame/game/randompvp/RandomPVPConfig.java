package com.Lccc.minigame.game.randompvp;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import java.util.List;
import java.util.Map;

public class RandomPVPConfig {

    public static final Location LOBBY = new Location(Bukkit.getWorld("world"), 1479, 137, 1525);

    // 主武器
    public static final Material[] PRIMARY_WEAPONS = {
            Material.WOODEN_SWORD, Material.STONE_SWORD, Material.IRON_SWORD, Material.DIAMOND_SWORD,
            Material.STICK, Material.TRIDENT, Material.MACE
    };

    // 副武器（含数量特殊处理）
    public static final Material[] SECONDARY_WEAPONS = {
            Material.IRON_AXE, Material.FISHING_ROD, Material.SHIELD,
            Material.SNOWBALL, Material.DIAMOND_AXE, Material.BOW
    };

    // 头盔
    public static final Material[] HELMETS = {
            Material.LEATHER_HELMET, Material.IRON_HELMET, Material.DIAMOND_HELMET,
            Material.GOLDEN_HELMET, Material.NETHERITE_HELMET, Material.TURTLE_HELMET, Material.CHAINMAIL_HELMET
    };

    // 胸甲
    public static final Material[] CHESTPLATES = {
            Material.LEATHER_CHESTPLATE, Material.IRON_CHESTPLATE, Material.DIAMOND_CHESTPLATE,
            Material.GOLDEN_CHESTPLATE, Material.NETHERITE_CHESTPLATE, Material.CHAINMAIL_CHESTPLATE
    };

    // 护腿
    public static final Material[] LEGGINGS = {
            Material.LEATHER_LEGGINGS, Material.IRON_LEGGINGS, Material.DIAMOND_LEGGINGS,
            Material.GOLDEN_LEGGINGS, Material.NETHERITE_LEGGINGS, Material.CHAINMAIL_LEGGINGS
    };

    // 靴子
    public static final Material[] BOOTS = {
            Material.LEATHER_BOOTS, Material.IRON_BOOTS, Material.DIAMOND_BOOTS,
            Material.GOLDEN_BOOTS, Material.NETHERITE_BOOTS, Material.CHAINMAIL_BOOTS
    };

    // 道具
    public static final Material[] ITEMS = {
            Material.GOLDEN_APPLE, Material.ENDER_PEARL, Material.TOTEM_OF_UNDYING,
            Material.POTION, Material.SPLASH_POTION, Material.POTION, Material.WIND_CHARGE
    };

    public static final int ROLL_DURATION = 5; // 滚动秒数
}