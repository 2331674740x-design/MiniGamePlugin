package com.Lccc.minigame.game;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

public abstract class GameBase {

    protected final JavaPlugin plugin;
    protected boolean running = false;

    public GameBase(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    public abstract void start();
    public abstract void end();
    public abstract void addPlayer(Player player);
    public abstract void removePlayer(Player player);

    public boolean isRunning() {
        return running;
    }

    protected void applyNightVision() {
        for (Player p : Bukkit.getOnlinePlayers()) {
            p.addPotionEffect(new PotionEffect(PotionEffectType.NIGHT_VISION, PotionEffect.INFINITE_DURATION, 255, false, false));
        }
    }
}