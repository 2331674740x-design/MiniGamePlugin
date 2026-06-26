package com.Lccc.minigame;

import org.bukkit.Material;
import org.bukkit.Location;

public class GameInfo {

    private final String name;          // 游戏名称
    private final Material material;    // 展示方块
    private final String displayName;   // 方块显示名
    private final int slot;             // GUI槽位
    private Location lobbyLocation;     // 准备大厅坐标

    public GameInfo(String name, Material material, String displayName, int slot) {
        this.name = name;
        this.material = material;
        this.displayName = displayName;
        this.slot = slot;
        this.lobbyLocation = null;
    }

    public String getName() {
        return name;
    }

    public Material getMaterial() {
        return material;
    }

    public String getDisplayName() {
        return displayName;
    }

    public int getSlot() {
        return slot;
    }

    public Location getLobbyLocation() {
        return lobbyLocation;
    }

    public void setLobbyLocation(Location location) {
        this.lobbyLocation = location;
    }
}
