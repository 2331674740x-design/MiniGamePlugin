package com.Lccc.minigame;

import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.java.JavaPlugin;

public final class MiniGamePlugin extends JavaPlugin {

    private GameManager gameManager;
    private GameGUI gameGUI;

    @Override
    public void onEnable() {
        gameManager = new GameManager();
        gameGUI = new GameGUI(gameManager);
        Bukkit.dispatchCommand(Bukkit.getConsoleSender(), "gamerule sendCommandFeedback false");

        GameListener listener = new GameListener(gameManager, gameGUI);
        getServer().getPluginManager().registerEvents(listener, this);

        new HostCommand(gameManager, listener, this);

        for (Player player : Bukkit.getOnlinePlayers()) {
            if (player.getInventory().getItem(0) == null || player.getInventory().getItem(0).getType() != Material.COMPASS) {
                ItemStack compass = new ItemStack(Material.COMPASS);
                ItemMeta meta = compass.getItemMeta();
                meta.displayName(Component.text("§6游戏菜单"));
                compass.setItemMeta(meta);
                player.getInventory().setItem(0, compass);
            }
        }

        getLogger().info("小游戏插件已启用！");
    }

    @Override
    public void onDisable() {
        getLogger().info("小游戏插件已卸载！");
    }
}
