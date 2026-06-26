package com.Lccc.minigame;

import io.papermc.paper.command.brigadier.BasicCommand;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.jspecify.annotations.Nullable;
import java.util.ArrayList;

import java.util.Iterator;
import java.util.List;

@SuppressWarnings("UnstableApiUsage")
public class HostCommand implements BasicCommand {

    private final GameManager gameManager;
    private final GameListener gameListener;
    private final JavaPlugin plugin;

    public HostCommand(GameManager gameManager, GameListener gameListener, JavaPlugin plugin) {
        this.gameManager = gameManager;
        this.gameListener = gameListener;
        this.plugin = plugin;

        plugin.getLifecycleManager().registerEventHandler(LifecycleEvents.COMMANDS, event -> {
            event.registrar().register("host", "指定Host玩家", List.of("host"), this);
            event.registrar().register("hub", "返回游戏大厅", List.of("hub"), new HubCommand());
            event.registrar().register("clearboss", "清除所有BossBar", List.of("clearboss"), new ClearBossCommand());
            event.registrar().register("skipdiscuss", "跳过讨论", List.of("skipdiscuss"), new SkipDiscussCommand());
            event.registrar().register("vote", "投票", List.of("vote"), new VoteCommand());
            event.registrar().register("curse", "预言", List.of("curse"), new CurseCommand());
        });
    }

    @Override
    public void execute(CommandSourceStack stack, String[] args) {
        if (args.length < 1) {
            stack.getSender().sendMessage(Component.text("用法: /host <玩家ID>", NamedTextColor.RED));
            return;
        }
        Player target = Bukkit.getPlayer(args[0]);
        if (target == null) {
            stack.getSender().sendMessage(Component.text("玩家不在线或不存在", NamedTextColor.RED));
            return;
        }
        gameManager.addHost(target);
        stack.getSender().sendMessage(Component.text(target.getName() + " 已成为Host", NamedTextColor.GREEN));
        target.sendMessage(Component.text("你已成为小游戏Host！", NamedTextColor.GOLD));
    }

    @Override
    public @Nullable String permission() {
        return "minigame.host";
    }

    private class HubCommand implements BasicCommand {
        @Override
        public void execute(CommandSourceStack stack, String[] args) {
            if (!(stack.getSender() instanceof Player player)) {
                stack.getSender().sendMessage(Component.text("仅玩家可使用此命令", NamedTextColor.RED));
                return;
            }
            if (!gameManager.isHost(player)) {
                stack.getSender().sendMessage(Component.text("不可操作", NamedTextColor.RED));
                return;
            }
            gameListener.returnAllPlayersToLobby();
            stack.getSender().sendMessage(Component.text("所有玩家已返回游戏大厅", NamedTextColor.GREEN));
        }
    }

    private class ClearBossCommand implements BasicCommand {
        @Override
        public void execute(CommandSourceStack stack, String[] args) {
            // 收集所有BossBar
            List<org.bukkit.boss.BossBar> bars = new ArrayList<>();
            Bukkit.getBossBars().forEachRemaining(bars::add);
            for (org.bukkit.boss.BossBar bar : bars) {
                bar.removeAll();
            }
            // 清除队伍和计分板
            for (Player p : Bukkit.getOnlinePlayers()) {
                org.bukkit.scoreboard.Scoreboard sb = p.getScoreboard();
                for (org.bukkit.scoreboard.Team t : sb.getTeams()) if (t.hasPlayer(p)) t.removePlayer(p);
                p.setScoreboard(Bukkit.getScoreboardManager().getMainScoreboard());
            }
            stack.getSender().sendMessage(Component.text("已清除 " + bars.size() + " 个BossBar、队伍和计分板"));
        }
    }
    private class SkipDiscussCommand implements BasicCommand {
        @Override
        public void execute(CommandSourceStack stack, String[] args) {
            if (stack.getSender() instanceof Player player) {
                // 通过GameListener获取当前的ProphetGame
                gameListener.skipDiscussion();
            }
        }
    }

    private class VoteCommand implements BasicCommand {
        @Override
        public void execute(CommandSourceStack stack, String[] args) {
            if (stack.getSender() instanceof Player player && args.length > 0) {
                gameListener.castVote(player, args[0]);
            }
        }
    }

    private class CurseCommand implements BasicCommand {
        @Override
        public void execute(CommandSourceStack stack, String[] args) {
            if (stack.getSender() instanceof Player player && args.length > 0) {
                gameListener.curseTarget(player, args[0]);
            }
        }
    }
}