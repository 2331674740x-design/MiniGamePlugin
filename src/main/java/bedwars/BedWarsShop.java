package com.Lccc.minigame.game.bedwars;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.PotionMeta;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import java.util.List;
import java.util.Map;

public class BedWarsShop {

    private final BedWarsGame game;
    private static final String SHOP_TITLE = "物品商店";
    private static final String UPGRADE_TITLE = "团队增益商店";

    private static final Map<String, Material> RESOURCE_MAT = Map.of(
            "iron", Material.IRON_INGOT, "gold", Material.GOLD_INGOT,
            "diamond", Material.DIAMOND, "emerald", Material.EMERALD
    );

    public BedWarsShop(BedWarsGame game) { this.game = game; }

    public void openShop(Player player, boolean isUpgrade) { openShop(player, isUpgrade, "quick"); }
    public void openShop(Player player, boolean isUpgrade, String category) {
        Inventory gui = Bukkit.createInventory(null, 54, Component.text(isUpgrade ? UPGRADE_TITLE : SHOP_TITLE));
        if (isUpgrade) openUpgradeShop(player, gui);
        else openNormalShop(player, gui, category);
        player.openInventory(gui);
    }

    private void openNormalShop(Player player, Inventory gui, String category) {
        setItem(gui, 0, Material.NETHER_STAR, "§b快速购买"); setItem(gui, 1, Material.CLAY_BALL, "§6方块");
        setItem(gui, 2, Material.GOLDEN_SWORD, "§e武器"); setItem(gui, 3, Material.CHAINMAIL_BOOTS, "§7盔甲");
        setItem(gui, 4, Material.STONE_PICKAXE, "§7工具"); setItem(gui, 5, Material.BOW, "§a远程");
        setItem(gui, 6, Material.BREWING_STAND, "§d药水"); setItem(gui, 7, Material.TNT, "§c道具");
        for (int i = 9; i < 18; i++) setItem(gui, i, Material.BLACK_STAINED_GLASS_PANE, " ");
        switch (category) {
            case "quick" -> fillQuick(player, gui); case "blocks" -> fillBlocks(player, gui);
            case "weapons" -> fillWeapons(gui); case "armor" -> fillArmor(gui);
            case "tools" -> fillTools(player, gui); case "ranged" -> fillRanged(gui);
            case "potions" -> fillPotions(gui); case "items" -> fillItems(gui);
        }
    }

    private void fillQuick(Player player, Inventory gui) {
        BedWarsGame.Team team = game.getTeam(player);
        Material woolMat = team == BedWarsGame.Team.RED ? Material.RED_WOOL : Material.BLUE_WOOL;
        setItem(gui, 18, woolMat, "§f羊毛×16", "§7花费: 4铁", "iron", 4, "wool16");
        setItem(gui, 19, Material.GOLDEN_APPLE, "§e金苹果", "§7花费: 3金", "gold", 3, "golden_apple");
        setItem(gui, 20, Material.STONE_SWORD, "§7石剑", "§7花费: 10铁", "iron", 10, "stone_sword");
        setItem(gui, 21, Material.IRON_SWORD, "§f铁剑", "§7花费: 7金", "gold", 7, "iron_sword");
        setItem(gui, 22, Material.DIAMOND_SWORD, "§b钻剑", "§7花费: 3绿宝石", "emerald", 3, "diamond_sword");
        setItem(gui, 23, Material.CHAINMAIL_LEGGINGS, "§7永久锁链盔甲", "§7花费: 24铁", "iron", 24, "armor_chain");
        setItem(gui, 24, Material.IRON_LEGGINGS, "§f永久铁锭胸甲", "§7花费: 12金", "gold", 12, "armor_iron");
        setItem(gui, 25, Material.DIAMOND_LEGGINGS, "§b永久钻石胸甲", "§7花费: 6绿宝石", "emerald", 6, "armor_diamond");

        String pick = game.getPickaxeTier(player); String axe = game.getAxeTier(player);
        String nextAxe = nextTier(axe); String nextPick = nextTier(pick);
        if (nextAxe == null) setItem(gui, 26, Material.GRAY_STAINED_GLASS_PANE, "§7斧 §a已满级");
        else setItem(gui, 26, getTierMaterial(nextAxe, true), "§7" + tierName(nextAxe) + "斧", "§7永久 | 花费: " + tierCost(nextAxe), tierCostType(nextAxe), tierCost(nextAxe), "axe_" + nextAxe);
        if (nextPick == null) setItem(gui, 28, Material.GRAY_STAINED_GLASS_PANE, "§7镐 §a已满级");
        else setItem(gui, 28, getTierMaterial(nextPick, false), "§7" + tierName(nextPick) + "镐", "§7永久 | 花费: " + tierCost(nextPick), tierCostType(nextPick), tierCost(nextPick), "pick_" + nextPick);
        if (!game.hasShears(player)) setItem(gui, 27, Material.SHEARS, "§7剪刀", "§7永久 | 花费: 20铁", "iron", 20, "shears");
        else setItem(gui, 27, Material.GRAY_STAINED_GLASS_PANE, "§7剪刀 §a已拥有");

        setItem(gui, 29, Material.BOW, "§a弓", "§7花费: 12金", "gold", 12, "bow");
        setItem(gui, 30, Material.ARROW, "§f箭×6", "§7花费: 2金", "gold", 2, "arrow6");
        setItem(gui, 31, Material.POTION, "§a跳跃V (45s)", "§7花费: 1绿宝石", "emerald", 1, "potion_jump");
        setItem(gui, 32, Material.POTION, "§b速度II (45s)", "§7花费: 1绿宝石", "emerald", 1, "potion_speed");
        setItem(gui, 33, Material.POTION, "§5隐身 (30s)", "§7花费: 2绿宝石", "emerald", 2, "potion_invis");
        setItem(gui, 34, Material.FIRE_CHARGE, "§c火焰弹", "§7花费: 40铁", "iron", 40, "fireball");
        setItem(gui, 35, Material.ENDER_PEARL, "§5末影珍珠", "§7花费: 4绿宝石", "emerald", 4, "ender_pearl");
    }

    private void fillBlocks(Player player, Inventory gui) {
        BedWarsGame.Team team = game.getTeam(player);
        Material woolMat = team == BedWarsGame.Team.RED ? Material.RED_WOOL : Material.BLUE_WOOL;
        setItem(gui, 18, woolMat, "§f羊毛×16", "§7花费: 4铁", "iron", 4, "wool16");
        setItem(gui, 19, Material.OAK_PLANKS, "§6木板×16", "§7花费: 4铁", "iron", 4, "planks16");
        setItem(gui, 20, Material.END_STONE, "§7末地石×12", "§7花费: 24铁", "iron", 24, "endstone12");
        setItem(gui, 21, Material.LADDER, "§7梯子×16", "§7花费: 4铁", "iron", 4, "ladder16");
        setItem(gui, 22, Material.GLASS, "§f抗爆玻璃×4", "§7花费: 12铁", "iron", 12, "glass4");
        setItem(gui, 23, Material.OBSIDIAN, "§8黑曜石×4", "§7花费: 4绿宝石", "emerald", 4, "obsidian4");
    }

    private void fillWeapons(Inventory gui) {
        setItem(gui, 18, Material.STONE_SWORD, "§7石剑", "§7花费: 10铁", "iron", 10, "stone_sword");
        setItem(gui, 19, Material.IRON_SWORD, "§f铁剑", "§7花费: 7金", "gold", 7, "iron_sword");
        setItem(gui, 20, Material.DIAMOND_SWORD, "§b钻剑", "§7花费: 3绿宝石", "emerald", 3, "diamond_sword");
    }

    private void fillArmor(Inventory gui) {
        setItem(gui, 18, Material.CHAINMAIL_LEGGINGS, "§7永久锁链盔甲", "§7花费: 24铁", "iron", 24, "armor_chain");
        setItem(gui, 19, Material.IRON_LEGGINGS, "§f永久铁锭胸甲", "§7花费: 12金", "gold", 12, "armor_iron");
        setItem(gui, 20, Material.DIAMOND_LEGGINGS, "§b永久钻石胸甲", "§7花费: 6绿宝石", "emerald", 6, "armor_diamond");
    }

    private void fillTools(Player player, Inventory gui) {
        String pick = game.getPickaxeTier(player); String axe = game.getAxeTier(player); boolean shears = game.hasShears(player);
        if (!shears) setItem(gui, 18, Material.SHEARS, "§7剪刀", "§7永久 | 花费: 20铁", "iron", 20, "shears");
        else setItem(gui, 18, Material.GRAY_STAINED_GLASS_PANE, "§7剪刀 §a已拥有");
        String nextAxe = nextTier(axe);
        if (nextAxe == null) setItem(gui, 19, Material.GRAY_STAINED_GLASS_PANE, "§7斧 §a已满级");
        else setItem(gui, 19, getTierMaterial(nextAxe, true), "§7" + tierName(nextAxe) + "斧", "§7永久 | 花费: " + tierCost(nextAxe), tierCostType(nextAxe), tierCost(nextAxe), "axe_" + nextAxe);
        String nextPick = nextTier(pick);
        if (nextPick == null) setItem(gui, 20, Material.GRAY_STAINED_GLASS_PANE, "§7镐 §a已满级");
        else setItem(gui, 20, getTierMaterial(nextPick, false), "§7" + tierName(nextPick) + "镐", "§7永久 | 花费: " + tierCost(nextPick), tierCostType(nextPick), tierCost(nextPick), "pick_" + nextPick);
    }

    private String nextTier(String cur) { return switch (cur) { case "none" -> "wood"; case "wood" -> "stone"; case "stone" -> "iron"; case "iron" -> "diamond"; default -> null; }; }
    private String tierName(String t) { return switch (t) { case "wood" -> "木"; case "stone" -> "石"; case "iron" -> "铁"; case "diamond" -> "钻"; default -> ""; }; }
    private int tierCost(String t) { return switch (t) { case "wood" -> 10; case "stone" -> 20; case "iron" -> 30; case "diamond" -> 3; default -> 0; }; }
    private String tierCostType(String t) { return t.equals("diamond") ? "emerald" : "iron"; }
    private Material getTierMaterial(String t, boolean axe) {
        return switch (t) { case "wood" -> axe ? Material.WOODEN_AXE : Material.WOODEN_PICKAXE; case "stone" -> axe ? Material.STONE_AXE : Material.STONE_PICKAXE; case "iron" -> axe ? Material.IRON_AXE : Material.IRON_PICKAXE; case "diamond" -> axe ? Material.DIAMOND_AXE : Material.DIAMOND_PICKAXE; default -> Material.BARRIER; };
    }

    private void fillRanged(Inventory gui) {
        setItem(gui, 18, Material.ARROW, "§f箭×6", "§7花费: 2金", "gold", 2, "arrow6");
        setItem(gui, 19, Material.BOW, "§a弓", "§7花费: 12金", "gold", 12, "bow");
        setItem(gui, 20, Material.BOW, "§a弓 (力量I)", "§7花费: 20金", "gold", 20, "bow_power1");
        setItem(gui, 21, Material.BOW, "§a弓 (力量I+冲击I)", "§7花费: 6绿宝石", "emerald", 6, "bow_power_punch");
    }

    private void fillPotions(Inventory gui) {
        setItem(gui, 18, Material.POTION, "§b速度II (45s)", "§7花费: 1绿宝石", "emerald", 1, "potion_speed");
        setItem(gui, 19, Material.POTION, "§a跳跃V (45s)", "§7花费: 1绿宝石", "emerald", 1, "potion_jump");
        setItem(gui, 20, Material.POTION, "§5隐身 (30s)", "§7花费: 2绿宝石", "emerald", 2, "potion_invis");
    }

    private void fillItems(Inventory gui) {
        setItem(gui, 18, Material.GOLDEN_APPLE, "§e金苹果", "§7花费: 3金", "gold", 3, "golden_apple");
        setItem(gui, 19, Material.FIRE_CHARGE, "§c火焰弹", "§7花费: 40铁", "iron", 40, "fireball");
        setItem(gui, 20, Material.TNT, "§cTNT", "§7花费: 8金", "gold", 8, "tnt");
        setItem(gui, 21, Material.ENDER_PEARL, "§5末影珍珠", "§7花费: 4绿宝石", "emerald", 4, "ender_pearl");
        setItem(gui, 22, Material.WATER_BUCKET, "§9水桶", "§7花费: 3金", "gold", 3, "water_bucket");
    }

    private void openUpgradeShop(Player player, Inventory gui) {
        int s = game.getUpgradeLevel(player, "sharpness"), p = game.getUpgradeLevel(player, "protection");
        int h = game.getUpgradeLevel(player, "haste"), ff = game.getUpgradeLevel(player, "slow_falling"), r = game.getUpgradeLevel(player, "resource");
        setUpgradeItem(gui, 10, Material.IRON_SWORD, "§c锋利强化", s, 1, 8, "diamond", "sharpness");
        setUpgradeItem(gui, 11, Material.IRON_CHESTPLATE, "§7盔甲强化", p, 4, new int[]{5,10,20,30}, "diamond", "protection");
        setUpgradeItem(gui, 12, Material.GOLDEN_PICKAXE, "§e急迫强化", h, 2, new int[]{4,6}, "diamond", "haste");
        setUpgradeItem(gui, 13, Material.DIAMOND_BOOTS, "§b摔落保护", ff, 2, new int[]{2,4}, "diamond", "slow_falling");
        setUpgradeItem(gui, 14, Material.FURNACE, "§8资源加速", r, 4, new int[]{4,8,12,16}, "diamond", "resource");
    }

    private void setUpgradeItem(Inventory gui, int slot, Material mat, String name, int cur, int max, int cost, String costType, String id) {
        if (cur >= max) setItem(gui, slot, Material.GRAY_STAINED_GLASS_PANE, name + " §a已满级");
        else setItem(gui, slot, mat, name + " §7(等级 " + (cur+1) + "/" + max + ")", "§7花费: " + cost + "钻", costType, cost, id);
    }
    private void setUpgradeItem(Inventory gui, int slot, Material mat, String name, int cur, int max, int[] costs, String costType, String id) {
        if (cur >= max) setItem(gui, slot, Material.GRAY_STAINED_GLASS_PANE, name + " §a已满级");
        else setItem(gui, slot, mat, name + " §7(等级 " + (cur+1) + "/" + max + ")", "§7花费: " + costs[cur] + "钻", costType, costs[cur], id);
    }

    public void handlePurchase(Player player, String id) {
        switch (id) {
            case "wool16" -> { BedWarsGame.Team team = game.getTeam(player); Material woolMat = team == BedWarsGame.Team.RED ? Material.RED_WOOL : Material.BLUE_WOOL; if (take(player,"iron",4)) { player.getInventory().addItem(new ItemStack(woolMat,16)); successSound(player); } }
            case "planks16" -> { if (take(player,"iron",4)) { player.getInventory().addItem(new ItemStack(Material.OAK_PLANKS,16)); successSound(player); } }
            case "endstone12" -> { if (take(player,"iron",24)) { player.getInventory().addItem(new ItemStack(Material.END_STONE,12)); successSound(player); } }
            case "ladder16" -> { if (take(player,"iron",4)) { player.getInventory().addItem(new ItemStack(Material.LADDER,16)); successSound(player); } }
            case "glass4" -> { if (take(player,"iron",12)) { player.getInventory().addItem(new ItemStack(Material.GLASS,4)); successSound(player); } }
            case "obsidian4" -> { if (take(player,"emerald",4)) { player.getInventory().addItem(new ItemStack(Material.OBSIDIAN,4)); successSound(player); } }
            case "stone_sword" -> { if (take(player,"iron",10)) { player.getInventory().addItem(new ItemStack(Material.STONE_SWORD)); game.applyUpgradeEnchants(player); successSound(player); } }
            case "iron_sword" -> { if (take(player,"gold",7)) { player.getInventory().addItem(new ItemStack(Material.IRON_SWORD)); game.applyUpgradeEnchants(player); successSound(player); } }
            case "diamond_sword" -> { if (take(player,"emerald",3)) { player.getInventory().addItem(new ItemStack(Material.DIAMOND_SWORD)); game.applyUpgradeEnchants(player); successSound(player); } }
            case "armor_chain" -> { String cur = game.getArmorTier(player); if (cur.equals("chain")||cur.equals("iron")||cur.equals("diamond")) { player.sendMessage(Component.text("不能降级购买！", NamedTextColor.RED)); failSound(player); return; } if (take(player,"iron",24)) { game.setArmorTier(player,"chain"); successSound(player); } }
            case "armor_iron" -> { String cur = game.getArmorTier(player); if (cur.equals("iron")||cur.equals("diamond")) { player.sendMessage(Component.text("不能降级购买！", NamedTextColor.RED)); failSound(player); return; } if (take(player,"gold",12)) { game.setArmorTier(player,"iron"); successSound(player); } }
            case "armor_diamond" -> { if (game.getArmorTier(player).equals("diamond")) { player.sendMessage(Component.text("不能降级购买！", NamedTextColor.RED)); failSound(player); return; } if (take(player,"emerald",6)) { game.setArmorTier(player,"diamond"); successSound(player); } }
            case "pick_wood" -> { if (game.getPickaxeTier(player).equals("none") && take(player,"iron",10)) { game.setPickaxeTier(player,"wood"); successSound(player); } }
            case "pick_stone" -> { if (game.getPickaxeTier(player).equals("wood") && take(player,"iron",20)) { game.setPickaxeTier(player,"stone"); successSound(player); } }
            case "pick_iron" -> { if (game.getPickaxeTier(player).equals("stone") && take(player,"iron",30)) { game.setPickaxeTier(player,"iron"); successSound(player); } }
            case "pick_diamond" -> { if (game.getPickaxeTier(player).equals("iron") && take(player,"emerald",3)) { game.setPickaxeTier(player,"diamond"); successSound(player); } }
            case "axe_wood" -> { if (game.getAxeTier(player).equals("none") && take(player,"iron",10)) { game.setAxeTier(player,"wood"); successSound(player); } }
            case "axe_stone" -> { if (game.getAxeTier(player).equals("wood") && take(player,"iron",20)) { game.setAxeTier(player,"stone"); successSound(player); } }
            case "axe_iron" -> { if (game.getAxeTier(player).equals("stone") && take(player,"iron",30)) { game.setAxeTier(player,"iron"); successSound(player); } }
            case "axe_diamond" -> { if (game.getAxeTier(player).equals("iron") && take(player,"emerald",3)) { game.setAxeTier(player,"diamond"); successSound(player); } }
            case "shears" -> { if (!game.hasShears(player) && take(player,"iron",20)) { game.setShears(player); successSound(player); } }
            case "arrow6" -> { if (take(player,"gold",2)) { player.getInventory().addItem(new ItemStack(Material.ARROW,6)); successSound(player); } }
            case "bow" -> { if (take(player,"gold",12)) { player.getInventory().addItem(new ItemStack(Material.BOW)); successSound(player); } }
            case "bow_power1" -> { if (take(player,"gold",20)) { player.getInventory().addItem(createBow("power1")); successSound(player); } }
            case "bow_power_punch" -> { if (take(player,"emerald",6)) { player.getInventory().addItem(createBow("power_punch")); successSound(player); } }
            case "potion_speed" -> { if (take(player,"emerald",1)) { player.getInventory().addItem(createPotion(PotionEffectType.SPEED,45*20,1)); successSound(player); } }
            case "potion_jump" -> { if (take(player,"emerald",1)) { player.getInventory().addItem(createPotion(PotionEffectType.JUMP_BOOST,45*20,4)); successSound(player); } }
            case "potion_invis" -> { if (take(player,"emerald",2)) { player.getInventory().addItem(createPotion(PotionEffectType.INVISIBILITY,30*20,0)); successSound(player); } }
            case "golden_apple" -> { if (take(player,"gold",3)) { player.getInventory().addItem(new ItemStack(Material.GOLDEN_APPLE)); successSound(player); } }
            case "fireball" -> { if (take(player,"iron",40)) { player.getInventory().addItem(new ItemStack(Material.FIRE_CHARGE)); successSound(player); } }
            case "tnt" -> { if (take(player,"gold",8)) { player.getInventory().addItem(new ItemStack(Material.TNT)); successSound(player); } }
            case "ender_pearl" -> { if (take(player,"emerald",4)) { player.getInventory().addItem(new ItemStack(Material.ENDER_PEARL)); successSound(player); } }
            case "water_bucket" -> { if (take(player,"gold",3)) { player.getInventory().addItem(new ItemStack(Material.WATER_BUCKET)); successSound(player); } }
            case "sharpness" -> { if (buyUpgrade(player,"sharpness",1,8,"diamond")) successSound(player); }
            case "protection" -> { if (buyUpgrade(player,"protection",4,new int[]{5,10,20,30},"diamond")) successSound(player); }
            case "haste" -> { if (buyUpgrade(player,"haste",2,new int[]{4,6},"diamond")) successSound(player); }
            case "slow_falling" -> { if (buyUpgrade(player,"slow_falling",2,new int[]{2,4},"diamond")) successSound(player); }
            case "resource" -> { if (buyUpgrade(player,"resource",4,new int[]{4,8,12,16},"diamond")) successSound(player); }
        }
    }

    private void successSound(Player player) { player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_HARP, 1.0f, 1.0f); }
    private void failSound(Player player) { player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_BASS, 1.0f, 1.0f); }

    private boolean take(Player player, String type, int amount) {
        Material mat = RESOURCE_MAT.get(type);
        if (!player.getInventory().contains(mat, amount)) { player.sendMessage(Component.text("资源不足！", NamedTextColor.RED)); failSound(player); return false; }
        player.getInventory().removeItem(new ItemStack(mat, amount));
        return true;
    }

    private boolean buyUpgrade(Player player, String type, int max, int cost, String costType) {
        if (game.getUpgradeLevel(player, type) >= max) return false;
        if (take(player, costType, cost)) { game.setUpgrade(player, type, game.getUpgradeLevel(player, type) + 1); return true; }
        return false;
    }
    private boolean buyUpgrade(Player player, String type, int max, int[] costs, String costType) {
        int cur = game.getUpgradeLevel(player, type);
        if (cur >= max) return false;
        if (take(player, costType, costs[cur])) { game.setUpgrade(player, type, cur + 1); return true; }
        return false;
    }

    private ItemStack createBow(String t) {
        ItemStack b = new ItemStack(Material.BOW); ItemMeta m = b.getItemMeta();
        if (t.equals("power1")) m.addEnchant(org.bukkit.enchantments.Enchantment.POWER, 1, true);
        else { m.addEnchant(org.bukkit.enchantments.Enchantment.POWER, 1, true); m.addEnchant(org.bukkit.enchantments.Enchantment.PUNCH, 1, true); }
        b.setItemMeta(m); return b;
    }
    private ItemStack createPotion(PotionEffectType type, int dur, int amp) {
        ItemStack p = new ItemStack(Material.POTION); PotionMeta pm = (PotionMeta) p.getItemMeta();
        pm.addCustomEffect(new PotionEffect(type, dur, amp), true); pm.displayName(Component.text("§f药水"));
        p.setItemMeta(pm); return p;
    }

    private void setItem(Inventory gui, int slot, Material mat, String name) {
        ItemStack item = new ItemStack(mat); ItemMeta meta = item.getItemMeta();
        meta.displayName(Component.text(name)); item.setItemMeta(meta); gui.setItem(slot, item);
    }
    private void setItem(Inventory gui, int slot, Material mat, String name, String lore, String costType, int cost, String id) {
        ItemStack item = new ItemStack(mat); ItemMeta meta = item.getItemMeta();
        meta.displayName(Component.text(name)); meta.lore(List.of(Component.text(lore)));
        item.setItemMeta(meta); gui.setItem(slot, item);
    }
}