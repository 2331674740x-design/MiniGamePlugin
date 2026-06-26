package com.Lccc.minigame;

import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.*;

public class GameGUI {

    private static final String GUI_TITLE_PAGE1 = "小游戏选择";
    private static final String GUI_TITLE_PAGE2 = "小游戏选择 - 第2页";
    private final GameManager gameManager;

    public GameGUI(GameManager gameManager) {
        this.gameManager = gameManager;
    }

    public void openPage1(Player player) {
        Inventory gui = Bukkit.createInventory(null, 27, Component.text(GUI_TITLE_PAGE1));

        for (GameInfo game : gameManager.getAllGames()) {
            if (game.getSlot() == -1) continue;
            ItemStack item = new ItemStack(game.getMaterial());
            ItemMeta meta = item.getItemMeta();
            meta.displayName(Component.text(game.getDisplayName()));
            meta.setEnchantmentGlintOverride(true);
            item.setItemMeta(meta);
            gui.setItem(game.getSlot(), item);
        }

        // 填充原最终决战位置（13号位）
        ItemStack placeholder = new ItemStack(Material.GRAY_STAINED_GLASS_PANE);
        ItemMeta placeholderMeta = placeholder.getItemMeta();
        placeholderMeta.displayName(Component.text(" "));
        placeholder.setItemMeta(placeholderMeta);
        gui.setItem(13, placeholder);

        ItemStack next = new ItemStack(Material.END_PORTAL_FRAME);
        ItemMeta nextMeta = next.getItemMeta();
        nextMeta.displayName(Component.text("§5下一页"));
        next.setItemMeta(nextMeta);
        gui.setItem(26, next);

        player.openInventory(gui);
    }

    public void openPage2(Player player) {
        Inventory gui = Bukkit.createInventory(null, 27, Component.text(GUI_TITLE_PAGE2));

        for (Map.Entry<Integer, GameInfo> entry : gameManager.getNewGames().entrySet()) {
            GameInfo game = entry.getValue();
            ItemStack item = new ItemStack(game.getMaterial());
            ItemMeta meta = item.getItemMeta();
            meta.displayName(Component.text(game.getDisplayName()));
            meta.setEnchantmentGlintOverride(true);
            item.setItemMeta(meta);
            gui.setItem(entry.getKey(), item);
        }

        ItemStack prev = new ItemStack(Material.END_PORTAL_FRAME);
        ItemMeta prevMeta = prev.getItemMeta();
        prevMeta.displayName(Component.text("§5上一页"));
        prev.setItemMeta(prevMeta);
        gui.setItem(18, prev);

        player.openInventory(gui);
    }
}