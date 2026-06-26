package com.Lccc.minigame.game.randompvp;

import com.Lccc.minigame.game.GameBase;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.*;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;

import java.util.*;

public class RandomPVPGame extends GameBase {

    private final Set<UUID> players = new HashSet<>();
    private final Set<UUID> rolled = new HashSet<>();
    private boolean started = false;
    private BukkitTask healTask;

    private static final String BOSSBAR_ID = "randompvp_main";

    private final RandomPVPListener listener;

    public RandomPVPGame(JavaPlugin plugin) {
        super(plugin);
        this.listener = new RandomPVPListener(this);
        plugin.getServer().getPluginManager().registerEvents(listener, plugin);
    }

    private void dispatch(String cmd) { Bukkit.dispatchCommand(Bukkit.getConsoleSender(), cmd); }

    @Override
    public void start() {
        running = true; started = false; players.clear(); rolled.clear();

        dispatch("bossbar add " + BOSSBAR_ID + " \"随机PVP准备就绪\"");
        dispatch("bossbar set " + BOSSBAR_ID + " color green");
        dispatch("bossbar set " + BOSSBAR_ID + " max 1");

        for (Player p : Bukkit.getOnlinePlayers()) {
            addPlayer(p); p.setGameMode(GameMode.ADVENTURE); p.teleport(RandomPVPConfig.LOBBY); p.getInventory().clear();
            dispatch("bossbar set " + BOSSBAR_ID + " players " + p.getName());
        }
        applyNightVision();
        Bukkit.getWorld("world").setGameRule(GameRule.NATURAL_REGENERATION, false);
        healTask = new BukkitRunnable() { @Override public void run() { for (UUID id : players) { Player p = Bukkit.getPlayer(id); if (p != null && p.getHealth() < 20) p.setHealth(Math.min(20, p.getHealth() + 2)); } } }.runTaskTimer(plugin, 40L, 40L);
        updateBossBar("随机PVP准备就绪！右键烟熏炉抽取装备！");
    }

    @Override
    public void end() {
        running = false; if (healTask != null) healTask.cancel();
        Bukkit.getWorld("world").setGameRule(GameRule.NATURAL_REGENERATION, true);
        dispatch("bossbar remove " + BOSSBAR_ID);
        players.clear(); rolled.clear();
    }

    @Override public void addPlayer(Player p) { players.add(p.getUniqueId()); }
    @Override public void removePlayer(Player p) { UUID id = p.getUniqueId(); players.remove(id); rolled.remove(id); }

    private void updateBossBar(String title) { dispatch("bossbar set " + BOSSBAR_ID + " name \"" + title + "\""); }

    public void openSlotMachine(Player player) {
        if (!players.contains(player.getUniqueId())) return;
        if (rolled.contains(player.getUniqueId())) { player.sendMessage(Component.text("你已经抽取过装备了！", NamedTextColor.RED)); return; }
        Inventory gui = Bukkit.createInventory(null, 27, Component.text("§5§l装备老虎机"));
        setGlass(gui, 0, Material.RED_STAINED_GLASS_PANE); setItem(gui, 1, Material.IRON_SWORD, "§c主武器"); setItem(gui, 2, Material.IRON_AXE, "§6副武器"); setItem(gui, 3, Material.LEATHER_HELMET, "§7头盔"); setItem(gui, 4, Material.LEATHER_CHESTPLATE, "§7胸甲"); setItem(gui, 5, Material.LEATHER_LEGGINGS, "§7护腿"); setItem(gui, 6, Material.LEATHER_BOOTS, "§7靴子"); setItem(gui, 7, Material.GOLDEN_APPLE, "§e道具"); setGlass(gui, 8, Material.RED_STAINED_GLASS_PANE);
        setGlass(gui, 9, Material.YELLOW_STAINED_GLASS_PANE); for (int i = 10; i <= 16; i++) setItem(gui, i, Material.GLASS_PANE, "§7?"); setGlass(gui, 17, Material.YELLOW_STAINED_GLASS_PANE);
        setGlass(gui, 18, Material.LIME_STAINED_GLASS_PANE); setItem(gui, 22, Material.GOLD_BLOCK, "§6§l抽取装备"); setGlass(gui, 26, Material.LIME_STAINED_GLASS_PANE);
        player.openInventory(gui);
    }

    public void startRolling(Player player) {
        if (!players.contains(player.getUniqueId())) return;
        if (rolled.contains(player.getUniqueId())) return;
        rolled.add(player.getUniqueId());
        if (!player.getOpenInventory().getTitle().contains("装备老虎机")) return;
        Inventory gui = player.getOpenInventory().getTopInventory();
        Random rand = new Random();
        Material[] results = new Material[7];
        results[0] = RandomPVPConfig.PRIMARY_WEAPONS[rand.nextInt(RandomPVPConfig.PRIMARY_WEAPONS.length)];
        results[1] = RandomPVPConfig.SECONDARY_WEAPONS[rand.nextInt(RandomPVPConfig.SECONDARY_WEAPONS.length)];
        results[2] = RandomPVPConfig.HELMETS[rand.nextInt(RandomPVPConfig.HELMETS.length)];
        results[3] = RandomPVPConfig.CHESTPLATES[rand.nextInt(RandomPVPConfig.CHESTPLATES.length)];
        results[4] = RandomPVPConfig.LEGGINGS[rand.nextInt(RandomPVPConfig.LEGGINGS.length)];
        results[5] = RandomPVPConfig.BOOTS[rand.nextInt(RandomPVPConfig.BOOTS.length)];
        results[6] = RandomPVPConfig.ITEMS[rand.nextInt(RandomPVPConfig.ITEMS.length)];

        new BukkitRunnable() { int tick=0, total=RandomPVPConfig.ROLL_DURATION*20; int[] ci=new int[7];
            @Override public void run() { if(tick>=total){ for(int i=0;i<7;i++) gui.setItem(10+i,new ItemStack(results[i])); giveResults(player,results); player.playSound(player.getLocation(),Sound.ENTITY_PLAYER_LEVELUP,1f,1f); player.closeInventory(); cancel(); return; }
                int r=(tick*12)%256,g=(tick*8+85)%256,b=(tick*16+170)%256; for(int s:new int[]{0,8,9,17,18,26}) setGlassColor(gui,s,r,g,b);
                int iv=1+tick/15; if(tick%iv==0){ for(int i=0;i<7;i++){ ci[i]=rand.nextInt(getArray(i).length); gui.setItem(10+i,new ItemStack(getArray(i)[ci[i]])); } player.playSound(player.getLocation(),Sound.BLOCK_NOTE_BLOCK_HARP,0.5f,1f); } tick++; }
        }.runTaskTimer(plugin,0L,1L);
    }

    private Material[] getArray(int s) { return switch(s){case 0->RandomPVPConfig.PRIMARY_WEAPONS;case 1->RandomPVPConfig.SECONDARY_WEAPONS;case 2->RandomPVPConfig.HELMETS;case 3->RandomPVPConfig.CHESTPLATES;case 4->RandomPVPConfig.LEGGINGS;case 5->RandomPVPConfig.BOOTS;case 6->RandomPVPConfig.ITEMS;default->new Material[]{Material.AIR};}; }

    private void giveResults(Player p, Material[] r) {
        p.getInventory().clear(); p.getInventory().setItem(0,new ItemStack(r[0]));
        if(r[1]==Material.SNOWBALL) p.getInventory().setItem(1,new ItemStack(Material.SNOWBALL,16));
        else if(r[1]==Material.BOW){ ItemStack b=new ItemStack(Material.BOW); b.addEnchantment(org.bukkit.enchantments.Enchantment.POWER,1); p.getInventory().setItem(1,b); p.getInventory().addItem(new ItemStack(Material.ARROW,32)); }
        else p.getInventory().setItem(1,new ItemStack(r[1]));
        p.getInventory().setHelmet(new ItemStack(r[2])); p.getInventory().setChestplate(new ItemStack(r[3])); p.getInventory().setLeggings(new ItemStack(r[4])); p.getInventory().setBoots(new ItemStack(r[5]));
        if(r[6]==Material.GOLDEN_APPLE) p.getInventory().addItem(new ItemStack(Material.GOLDEN_APPLE,3));
        else if(r[6]==Material.ENDER_PEARL) p.getInventory().addItem(new ItemStack(Material.ENDER_PEARL,3));
        else if(r[6]==Material.TOTEM_OF_UNDYING) p.getInventory().setItemInOffHand(new ItemStack(Material.TOTEM_OF_UNDYING));
        else if(r[6]==Material.WIND_CHARGE) p.getInventory().addItem(new ItemStack(Material.WIND_CHARGE,16));
        else if(r[6]==Material.POTION){ ItemStack po=new ItemStack(Material.POTION); org.bukkit.inventory.meta.PotionMeta pm=(org.bukkit.inventory.meta.PotionMeta)po.getItemMeta(); pm.addCustomEffect(new org.bukkit.potion.PotionEffect(org.bukkit.potion.PotionEffectType.SPEED,3600*20,0),true); po.setItemMeta(pm); p.getInventory().addItem(po); }
        else if(r[6]==Material.SPLASH_POTION){ ItemStack po=new ItemStack(Material.SPLASH_POTION,3); org.bukkit.inventory.meta.PotionMeta pm=(org.bukkit.inventory.meta.PotionMeta)po.getItemMeta(); pm.addCustomEffect(new org.bukkit.potion.PotionEffect(org.bukkit.potion.PotionEffectType.INSTANT_HEALTH,1,1),true); po.setItemMeta(pm); p.getInventory().addItem(po); }
    }

    private void setItem(Inventory gui, int slot, Material mat, String name) { ItemStack item=new ItemStack(mat); ItemMeta m=item.getItemMeta(); m.displayName(Component.text(name)); item.setItemMeta(m); gui.setItem(slot,item); }
    private void setGlass(Inventory gui, int slot, Material mat) { ItemStack item=new ItemStack(mat); ItemMeta m=item.getItemMeta(); m.displayName(Component.text(" ")); item.setItemMeta(m); gui.setItem(slot,item); }
    private void setGlassColor(Inventory gui, int slot, int r, int g, int b) { ItemStack glass=new ItemStack(Material.RED_STAINED_GLASS_PANE); ItemMeta m=glass.getItemMeta(); m.displayName(Component.text("§"+Integer.toHexString(r%16))); glass.setItemMeta(m); gui.setItem(slot,glass); }

    public boolean isInGame(Player p) { return players.contains(p.getUniqueId()); }
    public boolean hasRolled(Player p) { return rolled.contains(p.getUniqueId()); }
}