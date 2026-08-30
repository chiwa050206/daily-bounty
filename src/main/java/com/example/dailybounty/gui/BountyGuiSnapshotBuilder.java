package com.example.dailybounty.gui;

import com.example.dailybounty.DailyBountyMod;
import com.example.dailybounty.config.BountyConfig;
import com.example.dailybounty.config.RewardDefinition;
import com.example.dailybounty.config.TaskDefinition;
import com.example.dailybounty.data.BountyStateManager;
import com.example.dailybounty.data.ClaimHistoryEntry;
import com.example.dailybounty.data.PlayerBountyData;
import com.example.dailybounty.data.TaskProgress;
import com.example.dailybounty.reputation.ReputationService;
import com.example.dailybounty.task.TaskService;
import com.example.dailybounty.task.TaskType;
import net.minecraft.server.network.ServerPlayerEntity;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Converts authoritative server state into display-ready custom GUI data.
 */
public final class BountyGuiSnapshotBuilder {
    private static final DateTimeFormatter HISTORY_TIME_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private BountyGuiSnapshotBuilder() {
    }

    public static BountyGuiSnapshot build(ServerPlayerEntity player) {
        BountyConfig config = DailyBountyMod.getConfig();
        PlayerBountyData data = BountyStateManager.get(player.getEntityWorld().getServer())
                .getOrCreatePlayer(player, config);
        TaskService.BountySummary summary =
                TaskService.bountySummary(config, data);
        ReputationService.RankInfo rank =
                ReputationService.rankFor(data.getReputationTotal());

        List<TaskDefinition> dailyTasks =
                TaskService.currentDailyTasks(config, data);
        List<TaskDefinition> weeklyTasks =
                TaskService.currentWeeklyTasks(config, data);

        return new BountyGuiSnapshot(
                player.getGameProfile().name(),
                rank.title(),
                data.getReputationTotal(),
                rank.isHighest() ? "最高等级" : rank.nextTitle(),
                rank.remaining(data.getReputationTotal()),
                rank.isHighest(),
                summary.dailyCompleted(),
                summary.dailyTotal(),
                summary.weeklyCompleted(),
                summary.weeklyTotal(),
                summary.claimable(),
                data.isBountyNotifyEnabled(),
                data.getTotalCompleted(),
                data.getDailyCompletedTotal(),
                data.getWeeklyCompletedTotal(),
                data.getChallengeCompletedTotal(),
                mostCompletedCategory(data),
                config.getRewardProfile(),
                taskEntries(config, data, dailyTasks, false),
                taskEntries(config, data, weeklyTasks, true),
                historyEntries(data));
    }

    private static List<BountyGuiSnapshot.TaskEntry> taskEntries(
            BountyConfig config,
            PlayerBountyData data,
            List<TaskDefinition> tasks,
            boolean weekly) {
        List<BountyGuiSnapshot.TaskEntry> entries = new ArrayList<>();
        for (TaskDefinition task : tasks) {
            TaskProgress progress = data.findProgress(task.id);
            int current = progress == null ? 0 : progress.getProgress();
            boolean completed = progress != null && progress.isCompleted();
            boolean claimed = progress != null && progress.isClaimed();
            String categoryKey = ReputationService.categoryKey(task);
            entries.add(new BountyGuiSnapshot.TaskEntry(
                    weekly ? "weekly" : "daily",
                    safeText(task.id, "unknown"),
                    safeText(task.title, "未命名悬赏"),
                    goalDescription(task),
                    safeText(task.description, ""),
                    ReputationService.categoryName(categoryKey),
                    categoryKey,
                    typeDisplayName(task.type),
                    task.type == null
                            ? "unknown"
                            : task.type.name().toLowerCase(Locale.ROOT),
                    safeText(task.target, ""),
                    Math.max(1, task.amount),
                    current,
                    claimed ? "已领取" : completed ? "可领取" : "进行中",
                    completed,
                    claimed,
                    ReputationService.reputationFor(task, weekly),
                    rewardSummary(config, task),
                    rewardSource(config, task)));
        }
        return entries;
    }

    private static List<BountyGuiSnapshot.HistoryEntry> historyEntries(
            PlayerBountyData data) {
        List<BountyGuiSnapshot.HistoryEntry> entries = new ArrayList<>();
        for (ClaimHistoryEntry entry : data.getClaimHistory()) {
            entries.add(new BountyGuiSnapshot.HistoryEntry(
                    formatHistoryTime(entry.timestampMillis()),
                    safeText(historyTaskTitle(entry), "未知悬赏"),
                    historyPeriodName(entry.period()),
                    ReputationService.categoryName(entry.category()),
                    entry.reputationGained(),
                    safeText(entry.rewardSummary(), "无奖励")));
        }
        return entries;
    }

    private static String goalDescription(TaskDefinition task) {
        if (task.description != null && !task.description.isBlank()) {
            return task.description;
        }
        return switch (task.type) {
            case KILL_ENTITY -> "击杀 " + task.amount + " 个 " + task.target;
            case MINE_BLOCK -> "挖掘 " + task.amount + " 个 " + task.target;
            case HARVEST_CROP -> "收获 " + task.amount + " 个 " + task.target;
            case SUBMIT_ITEM -> "提交 " + task.amount + " 个 " + task.target;
            case FISHING -> "成功钓鱼 " + task.amount + " 次";
            case EXPLORE_BIOME -> "前往 " + task.target + " 群系";
            case VILLAGER_TRADE -> "完成 " + task.amount + " 次村民交易";
            case COLLECT_ITEM -> "收集 " + task.amount + " 个 " + task.target;
            case CRAFT_ITEM -> "合成 " + task.amount + " 个 " + task.target;
        };
    }

    private static String typeDisplayName(TaskType type) {
        return switch (type) {
            case KILL_ENTITY -> "击杀任务";
            case MINE_BLOCK -> "挖掘任务";
            case HARVEST_CROP -> "农业收获";
            case SUBMIT_ITEM -> "物品提交";
            case FISHING -> "钓鱼任务";
            case EXPLORE_BIOME -> "群系探索";
            case VILLAGER_TRADE -> "交易任务";
            case COLLECT_ITEM -> "物品收集";
            case CRAFT_ITEM -> "合成任务";
        };
    }

    private static String rewardSummary(
            BountyConfig config, TaskDefinition task) {
        List<RewardDefinition> rewards = config.resolveRewards(task);
        if (rewards == null || rewards.isEmpty()) {
            return "无奖励";
        }
        List<String> parts = new ArrayList<>();
        for (RewardDefinition reward : rewards) {
            if (reward == null || reward.type == null) {
                continue;
            }
            if (reward.type == RewardDefinition.RewardType.ITEM) {
                parts.add(safeText(reward.item, "未知物品") + "×" + reward.count);
            } else {
                parts.add("XP " + reward.amount);
            }
        }
        return parts.isEmpty() ? "无奖励" : String.join("，", parts);
    }

    private static String rewardSource(
            BountyConfig config, TaskDefinition task) {
        if (task.rewards != null && !task.rewards.isEmpty()) {
            return "任务内直接奖励";
        }
        return "rewardProfile " + safeText(config.getRewardProfile(), "默认")
                + " / " + safeText(task.rewardPool, "未设置奖励池");
    }

    private static String mostCompletedCategory(PlayerBountyData data) {
        String best = null;
        long bestCount = 0;
        Map<String, Long> counts = data.getCategoryCompletionCounts();
        for (String category : ReputationService.CATEGORY_KEYS) {
            long count = counts.getOrDefault(category, 0L);
            if (count > bestCount) {
                best = category;
                bestCount = count;
            }
        }
        return best == null
                ? "暂无" : ReputationService.categoryName(best) + "（" + bestCount + "）";
    }

    private static String formatHistoryTime(long timestampMillis) {
        try {
            return HISTORY_TIME_FORMAT.format(
                    Instant.ofEpochMilli(timestampMillis)
                            .atZone(ZoneId.systemDefault()));
        } catch (RuntimeException exception) {
            return Long.toString(timestampMillis);
        }
    }

    private static String historyPeriodName(String period) {
        return switch (period) {
            case "daily" -> "每日";
            case "weekly" -> "每周";
            default -> "未知";
        };
    }

    private static String historyTaskTitle(ClaimHistoryEntry entry) {
        if (entry.taskTitle() != null && !entry.taskTitle().isBlank()) {
            return entry.taskTitle();
        }
        return entry.taskId() == null || entry.taskId().isBlank()
                ? "未知悬赏" : entry.taskId();
    }

    private static String safeText(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value;
    }
}
