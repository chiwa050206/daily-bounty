package com.example.dailybounty.task;

import com.example.dailybounty.DailyBountyMod;
import com.example.dailybounty.config.BountyConfig;
import com.example.dailybounty.config.RewardDefinition;
import com.example.dailybounty.config.TaskDefinition;
import com.example.dailybounty.data.BountyStateManager;
import com.example.dailybounty.data.ClaimHistoryEntry;
import com.example.dailybounty.data.PlayerBountyData;
import com.example.dailybounty.data.TaskProgress;
import com.example.dailybounty.event.FishingProgressTracker;
import com.example.dailybounty.event.TradeProgressTracker;
import com.example.dailybounty.reputation.ReputationService;
import com.example.dailybounty.reward.RewardService;
import com.example.dailybounty.util.InventoryUtil;
import com.example.dailybounty.util.TextUtil;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.mob.HostileEntity;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.registry.tag.TagKey;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.ClickEvent;
import net.minecraft.text.HoverEvent;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.function.Predicate;

/**
 * Coordinates current task display, event progress and reward claims.
 */
public final class TaskService {
    private static final int HISTORY_PAGE_SIZE = 8;
    private static final DateTimeFormatter HISTORY_TIME_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private TaskService() {
    }

    public static List<String> taskIds() {
        return DailyBountyMod.getConfig().allTasks().stream()
                .map(task -> task.id)
                .toList();
    }

    public static void showAll(ServerPlayerEntity player) {
        BountyConfig config = DailyBountyMod.getConfig();
        PlayerBountyData data = playerData(player, config);
        player.sendMessage(TextUtil.info("当前任务："), false);
        showSection(player, "每日", currentDailyTasks(config, data), data);
        showSection(player, "每周", currentWeeklyTasks(config, data), data);
    }

    public static void showBoard(ServerPlayerEntity player) {
        BountyConfig config = DailyBountyMod.getConfig();
        PlayerBountyData data = playerData(player, config);
        List<TaskDefinition> dailyTasks = currentDailyTasks(config, data);
        List<TaskDefinition> weeklyTasks = currentWeeklyTasks(config, data);

        ReputationService.RankInfo rank =
                ReputationService.rankFor(data.getReputationTotal());
        player.sendMessage(Text.literal(
                "悬赏等级：" + rank.title()
                        + " | 声望：" + data.getReputationTotal())
                .formatted(Formatting.YELLOW), false);
        showBoardSection(player, "每日悬赏板", "今日任务", dailyTasks, data);
        showBoardSection(player, "每周悬赏", "本周任务", weeklyTasks, data);

        MutableText claimAll = Text.literal("  ")
                .append(commandButton(
                        "[领取全部]",
                        "/bounty claimall",
                        "点击领取全部可领取奖励",
                        Formatting.GREEN))
                .append(Text.literal("  手动命令：/bounty claimall")
                        .formatted(Formatting.DARK_GRAY));
        player.sendMessage(claimAll, false);
        player.sendMessage(Text.literal(
                "  悬赏板是当前状态快照；完成或领取后重新输入 /bounty board 刷新。")
                .formatted(Formatting.DARK_GRAY), false);
        player.sendMessage(detailLine(data.isBountyNotifyEnabled()
                ? "提醒：开启"
                : "提醒：关闭，输入 /bounty notify on 开启"), false);
    }

    public static void showDaily(ServerPlayerEntity player) {
        BountyConfig config = DailyBountyMod.getConfig();
        PlayerBountyData data = playerData(player, config);
        player.sendMessage(TextUtil.info("每日任务："), false);
        showSection(player, "每日", currentDailyTasks(config, data), data);
        player.sendMessage(Text.literal(
                "  输入 /bounty info <taskId> 查看任务目标和奖励。")
                .formatted(Formatting.DARK_GRAY), false);
    }

    public static void showWeekly(ServerPlayerEntity player) {
        BountyConfig config = DailyBountyMod.getConfig();
        PlayerBountyData data = playerData(player, config);
        player.sendMessage(TextUtil.info("每周任务："), false);
        showSection(player, "每周", currentWeeklyTasks(config, data), data);
        player.sendMessage(Text.literal(
                "  输入 /bounty info <taskId> 查看任务目标和奖励。")
                .formatted(Formatting.DARK_GRAY), false);
    }

    public static void showProgress(ServerPlayerEntity player) {
        BountyConfig config = DailyBountyMod.getConfig();
        PlayerBountyData data = playerData(player, config);
        List<TaskDefinition> dailyTasks = currentDailyTasks(config, data);
        List<TaskDefinition> weeklyTasks = currentWeeklyTasks(config, data);

        player.sendMessage(TextUtil.info("每日任务进度："), false);
        showSection(player, "每日", dailyTasks, data);
        player.sendMessage(TextUtil.info("每周任务进度："), false);
        showSection(player, "每周", weeklyTasks, data);

        List<TaskDefinition> allTasks = new ArrayList<>(dailyTasks);
        allTasks.addAll(weeklyTasks);
        int claimable = 0;
        int claimed = 0;
        for (TaskDefinition task : allTasks) {
            TaskProgress progress = data.findProgress(task.id);
            if (progress == null) {
                continue;
            }
            if (progress.isClaimed()) {
                claimed++;
            } else if (progress.isCompleted()) {
                claimable++;
            }
        }
        player.sendMessage(TextUtil.info(
                "汇总：可领取 " + claimable + " 个，已领取 " + claimed + " 个。"), false);
        if (claimable > 0) {
            player.sendMessage(TextUtil.success(
                    "输入 /bounty claimall 可以领取全部已完成奖励。"), false);
        }
    }

    public static void showInfo(ServerPlayerEntity player, String taskId) {
        BountyConfig config = DailyBountyMod.getConfig();
        PlayerBountyData data = playerData(player, config);
        List<TaskDefinition> dailyTasks = currentDailyTasks(config, data);
        List<TaskDefinition> weeklyTasks = currentWeeklyTasks(config, data);
        TaskDefinition task = findById(dailyTasks, taskId);
        String period = "每日";
        if (task == null) {
            task = findById(weeklyTasks, taskId);
            period = "每周";
        }
        if (task == null) {
            player.sendMessage(
                    TextUtil.error("当前周期没有这个任务：" + taskId), false);
            return;
        }

        TaskProgress progress = data.findProgress(task.id);
        int current = progress == null ? 0 : progress.getProgress();
        boolean completed = progress != null && progress.isCompleted();
        boolean claimed = progress != null && progress.isClaimed();
        String status = claimed ? "已领取" : completed ? "已完成可领取" : "进行中";

        player.sendMessage(TextUtil.info("任务详情：" + task.title), false);
        player.sendMessage(detailLine("taskId：" + task.id), false);
        player.sendMessage(detailLine("类型：" + period), false);
        player.sendMessage(detailLine("任务类型：" + taskTypeName(task.type)), false);
        player.sendMessage(detailLine(
                "分类：" + categoryOf(task).displayName()), false);
        player.sendMessage(detailLine(
                "声望：+" + ReputationService.reputationFor(
                        task, "每周".equals(period))), false);
        player.sendMessage(detailLine("目标：" + task.target), false);
        player.sendMessage(detailLine(
                "当前进度：" + current + "/" + task.amount + "，状态：" + status), false);
        if (task.type == TaskType.SUBMIT_ITEM && !completed && !claimed) {
            player.sendMessage(detailLine(
                    "提交指令：/bounty submit " + task.id + " [amount]"), false);
        }
        player.sendMessage(detailLine("奖励："), false);

        List<RewardDefinition> rewards = config.resolveRewards(task);
        if (!RewardService.canGrant(rewards)) {
            player.sendMessage(Text.literal("    奖励配置无效，请联系管理员。")
                    .formatted(Formatting.RED), false);
            return;
        }
        for (RewardDefinition reward : rewards) {
            String description = reward.type == RewardDefinition.RewardType.ITEM
                    ? reward.item + " x" + reward.count
                    : "经验值 x" + reward.amount;
            player.sendMessage(Text.literal("    - " + description)
                    .formatted(Formatting.GRAY), false);
        }
    }

    public static boolean claim(ServerPlayerEntity player, String taskId) {
        BountyConfig config = DailyBountyMod.getConfig();
        BountyStateManager state = BountyStateManager.get(player.getEntityWorld().getServer());
        PlayerBountyData data = state.getOrCreatePlayer(player, config);
        ClaimOutcome outcome = claimInternal(
                player, taskId, config, data, true, "claim");
        if (outcome.success()) {
            state.saveNow(player.getEntityWorld().getServer());
        }
        return outcome.success();
    }

    public static int claimAll(ServerPlayerEntity player) {
        BountyConfig config = DailyBountyMod.getConfig();
        BountyStateManager state = BountyStateManager.get(player.getEntityWorld().getServer());
        PlayerBountyData data = state.getOrCreatePlayer(player, config);
        List<String> claimableIds = currentTasks(config, data).stream()
                .filter(task -> {
                    TaskProgress progress = data.findProgress(task.id);
                    return progress != null
                            && progress.isCompleted()
                            && !progress.isClaimed();
                })
                .map(task -> task.id)
                .toList();

        int claimed = 0;
        Map<String, Long> itemTotals = new LinkedHashMap<>();
        long xpTotal = 0;
        long reputationTotal = 0;
        for (String taskId : claimableIds) {
            ClaimOutcome outcome =
                    claimInternal(
                            player, taskId, config, data, false, "claimall");
            if (outcome.success()) {
                claimed++;
                reputationTotal += outcome.reputationAwarded();
                for (RewardDefinition reward : outcome.rewards()) {
                    if (reward.type == RewardDefinition.RewardType.ITEM) {
                        itemTotals.merge(
                                reward.item, reward.count.longValue(), Long::sum);
                    } else {
                        xpTotal += reward.amount;
                    }
                }
            }
        }
        if (claimed == 0) {
            player.sendMessage(TextUtil.info("目前没有可领取的任务奖励。"), false);
            return 0;
        }
        state.saveNow(player.getEntityWorld().getServer());
        player.sendMessage(TextUtil.success(
                "本次领取了 " + claimed + " 个任务。"), false);
        player.sendMessage(TextUtil.success(
                "奖励汇总：" + formatRewardSummary(itemTotals, xpTotal)), false);
        player.sendMessage(TextUtil.success(
                "声望汇总：+" + reputationTotal
                        + "，当前声望 " + data.getReputationTotal() + "。"), false);
        return claimed;
    }

    public static void showStats(
            ServerPlayerEntity viewer, ServerPlayerEntity target) {
        BountyConfig config = DailyBountyMod.getConfig();
        PlayerBountyData data = BountyStateManager.get(viewer.getEntityWorld().getServer())
                .getOrCreatePlayer(target, config);
        ReputationService.RankInfo rank =
                ReputationService.rankFor(data.getReputationTotal());
        String heading = viewer == target
                ? "悬赏统计：" : "悬赏统计：" + target.getGameProfile().name();

        viewer.sendMessage(TextUtil.info(heading), false);
        viewer.sendMessage(detailLine(
                "等级：" + rank.title() + "，总声望："
                        + data.getReputationTotal()), false);
        if (rank.isHighest()) {
            viewer.sendMessage(detailLine("下一等级：已达到最高等级"), false);
        } else {
            viewer.sendMessage(detailLine(
                    "下一等级：" + rank.nextTitle() + "，还需 "
                            + rank.remaining(data.getReputationTotal()) + " 声望"), false);
        }
        viewer.sendMessage(detailLine(
                "累计完成：" + data.getTotalCompleted()
                        + "（每日 " + data.getDailyCompletedTotal()
                        + "，每周 " + data.getWeeklyCompletedTotal()
                        + "，挑战 " + data.getChallengeCompletedTotal() + "）"), false);

        Map<String, Long> categoryCounts = data.getCategoryCompletionCounts();
        List<String> categoryParts = new ArrayList<>();
        for (String category : ReputationService.CATEGORY_KEYS) {
            categoryParts.add(ReputationService.categoryName(category)
                    + " " + categoryCounts.getOrDefault(category, 0L));
        }
        viewer.sendMessage(detailLine(
                "分类完成：" + String.join("，", categoryParts)), false);
        String favorite = mostCompletedCategory(categoryCounts);
        viewer.sendMessage(detailLine("最常完成分类：" + favorite), false);

        viewer.sendMessage(detailLine(
                "当前每日：" + periodProgressSummary(
                        currentDailyTasks(config, data), data)), false);
        viewer.sendMessage(detailLine(
                "当前每周：" + periodProgressSummary(
                        currentWeeklyTasks(config, data), data)), false);
        String historyCommand = viewer == target
                ? "/bounty history"
                : "/bounty history " + target.getGameProfile().name();
        viewer.sendMessage(detailLine(
                "最近记录：输入 " + historyCommand + " 查看最近领取记录"), false);
        viewer.sendMessage(detailLine(
                "悬赏提醒：" + (data.isBountyNotifyEnabled() ? "开启" : "关闭")), false);
        if (viewer == target) {
            viewer.sendMessage(detailLine(data.isBountyNotifyEnabled()
                    ? "输入 /bounty notify off 可关闭提醒"
                    : "输入 /bounty notify on 可开启提醒"), false);
        }
    }

    public static void showRank(ServerPlayerEntity player) {
        PlayerBountyData data = playerData(player, DailyBountyMod.getConfig());
        ReputationService.RankInfo rank =
                ReputationService.rankFor(data.getReputationTotal());
        player.sendMessage(TextUtil.info(
                "悬赏等级：" + rank.title() + "，声望 "
                        + data.getReputationTotal() + "。"), false);
        if (rank.isHighest()) {
            player.sendMessage(detailLine("你已达到最高悬赏等级。"), false);
        } else {
            player.sendMessage(detailLine(
                    "距离「" + rank.nextTitle() + "」还需 "
                            + rank.remaining(data.getReputationTotal()) + " 声望。"), false);
        }
        player.sendMessage(detailLine("声望通过成功领取悬赏奖励获得。"), false);
    }

    public static void showTop(ServerPlayerEntity viewer) {
        BountyConfig config = DailyBountyMod.getConfig();
        BountyStateManager state = BountyStateManager.get(viewer.getEntityWorld().getServer());
        state.getOrCreatePlayer(viewer, config);
        List<PlayerBountyData> ranking = state.getPlayers().stream()
                .sorted(Comparator
                        .comparingLong(PlayerBountyData::getReputationTotal).reversed()
                        .thenComparing(
                                Comparator.comparingLong(
                                        PlayerBountyData::getTotalCompleted).reversed())
                        .thenComparing(
                                TaskService::leaderboardName,
                                String.CASE_INSENSITIVE_ORDER)
                        .thenComparing(data -> data.getPlayerId().toString()))
                .limit(10)
                .toList();

        viewer.sendMessage(TextUtil.info("悬赏声望排行（前 10）："), false);
        if (ranking.isEmpty()) {
            viewer.sendMessage(detailLine("暂无已保存的玩家统计。"), false);
            return;
        }
        for (int index = 0; index < ranking.size(); index++) {
            PlayerBountyData data = ranking.get(index);
            viewer.sendMessage(Text.literal(
                    "  " + (index + 1) + ". " + leaderboardName(data)
                            + " | " + ReputationService.rankFor(
                                    data.getReputationTotal()).title()
                            + " | 声望 " + data.getReputationTotal()
                            + " | 完成 " + data.getTotalCompleted())
                    .formatted(index < 3 ? Formatting.GOLD : Formatting.GRAY), false);
        }
    }

    public static void showNotifyStatus(ServerPlayerEntity player) {
        PlayerBountyData data = playerData(player, DailyBountyMod.getConfig());
        player.sendMessage(TextUtil.info(
                "悬赏提醒当前为"
                        + (data.isBountyNotifyEnabled() ? "开启" : "关闭")
                        + "。"), false);
        player.sendMessage(detailLine(
                "可用指令：/bounty notify on | off | status"), false);
    }

    public static int setNotifyEnabled(
            ServerPlayerEntity player, boolean enabled) {
        BountyStateManager state = BountyStateManager.get(player.getEntityWorld().getServer());
        PlayerBountyData data =
                state.getOrCreatePlayer(player, DailyBountyMod.getConfig());
        boolean changed = data.setBountyNotifyEnabled(enabled);
        if (enabled) {
            data.markClaimableReminder(System.currentTimeMillis());
            data.synchronizeNotifiedCycleKeys();
        }
        if (changed || enabled) {
            state.saveNow(player.getEntityWorld().getServer());
        }
        player.sendMessage(TextUtil.success(
                enabled ? "悬赏提醒已开启。" : "悬赏提醒已关闭。"), false);
        return 1;
    }

    public static BountySummary bountySummary(
            BountyConfig config, PlayerBountyData data) {
        List<TaskDefinition> dailyTasks = currentDailyTasks(config, data);
        List<TaskDefinition> weeklyTasks = currentWeeklyTasks(config, data);
        int dailyCompleted = completedCount(dailyTasks, data);
        int weeklyCompleted = completedCount(weeklyTasks, data);
        int claimable = claimableCount(dailyTasks, data)
                + claimableCount(weeklyTasks, data);
        return new BountySummary(
                dailyCompleted,
                dailyTasks.size(),
                weeklyCompleted,
                weeklyTasks.size(),
                claimable);
    }

    public static void showHistory(
            ServerPlayerEntity viewer, ServerPlayerEntity target, int requestedPage) {
        PlayerBountyData data = BountyStateManager.get(viewer.getEntityWorld().getServer())
                .getOrCreatePlayer(target, DailyBountyMod.getConfig());
        List<ClaimHistoryEntry> history = data.getClaimHistory();
        if (history.isEmpty()) {
            viewer.sendMessage(TextUtil.info(
                    "暂无悬赏领取记录。完成任务并领取奖励后会显示在这里。"), false);
            return;
        }

        int totalPages =
                (history.size() + HISTORY_PAGE_SIZE - 1) / HISTORY_PAGE_SIZE;
        if (requestedPage < 1 || requestedPage > totalPages) {
            viewer.sendMessage(TextUtil.error(
                    "历史页码无效，可用范围：1-" + totalPages + "。"), false);
            return;
        }

        String owner = viewer == target
                ? "" : target.getGameProfile().name() + " 的";
        viewer.sendMessage(TextUtil.info(
                owner + "最近领取记录 " + requestedPage + "/" + totalPages), false);
        int start = (requestedPage - 1) * HISTORY_PAGE_SIZE;
        int end = Math.min(start + HISTORY_PAGE_SIZE, history.size());
        for (int index = start; index < end; index++) {
            ClaimHistoryEntry entry = history.get(index);
            viewer.sendMessage(Text.literal(
                    "  " + (index + 1) + ". " + formatHistoryTime(
                            entry.timestampMillis())
                            + " [" + historyPeriodName(entry.period()) + "]"
                            + "[" + ReputationService.categoryName(
                                    entry.category()) + "] "
                            + historyTaskTitle(entry)
                            + " +" + entry.reputationGained() + " 声望"
                            + " | " + safeHistoryReward(entry.rewardSummary()))
                    .formatted(Formatting.GRAY), false);
        }

        if (requestedPage < totalPages) {
            String command = viewer == target
                    ? "/bounty history " + (requestedPage + 1)
                    : "/bounty history " + target.getGameProfile().name()
                            + " " + (requestedPage + 1);
            viewer.sendMessage(detailLine(
                    "下一页：" + command), false);
        }
    }

    public static boolean submit(
            ServerPlayerEntity player, String taskId, Integer requestedAmount) {
        BountyConfig config = DailyBountyMod.getConfig();
        BountyStateManager state = BountyStateManager.get(player.getEntityWorld().getServer());
        PlayerBountyData data = state.getOrCreatePlayer(player, config);
        TaskDefinition task = findById(currentTasks(config, data), taskId);
        if (task == null) {
            player.sendMessage(
                    TextUtil.error("当前周期任务不存在：" + taskId), false);
            return false;
        }
        if (task.type != TaskType.SUBMIT_ITEM) {
            player.sendMessage(
                    TextUtil.error("该任务不能提交物品：" + taskId), false);
            return false;
        }

        TaskProgress progress = data.findProgress(task.id);
        if (progress == null) {
            player.sendMessage(
                    TextUtil.error("该任务的进度数据不可用，请联系管理员。"), false);
            return false;
        }
        if (progress.isClaimed()) {
            player.sendMessage(TextUtil.error("该任务奖励已经领取过。"), false);
            return false;
        }
        if (progress.isCompleted()) {
            player.sendMessage(TextUtil.info(
                    "该任务已经完成，可使用 /bounty claim " + task.id + " 领取奖励。"), false);
            return false;
        }
        if (requestedAmount != null && requestedAmount <= 0) {
            player.sendMessage(TextUtil.error("提交数量必须大于 0。"), false);
            return false;
        }

        Item item = resolveSubmitItem(task);
        if (item == null) {
            player.sendMessage(TextUtil.error(
                    "任务目标物品无效，请联系管理员：" + task.target), false);
            return false;
        }

        int remaining = task.amount - progress.getProgress();
        int requested = requestedAmount == null ? remaining : requestedAmount;
        int desired = Math.min(requested, remaining);
        int available = InventoryUtil.count(player, item);
        int toSubmit = Math.min(desired, available);
        if (toSubmit <= 0) {
            player.sendMessage(TextUtil.error(
                    "背包中没有可上交的目标物品：" + task.target), false);
            return false;
        }

        int removed;
        try {
            removed = InventoryUtil.remove(player, item, toSubmit);
        } catch (RuntimeException exception) {
            DailyBountyMod.LOGGER.error(
                    "Could not remove submitted item {} from player {}",
                    task.target, player.getGameProfile().name(), exception);
            player.sendMessage(TextUtil.error("扣除物品失败，任务进度未增加。"), false);
            return false;
        }
        if (removed != toSubmit) {
            DailyBountyMod.LOGGER.error(
                    "Expected to remove {} of {}, but removed {} for player {}",
                    toSubmit, task.target, removed, player.getGameProfile().name());
            player.sendMessage(TextUtil.error("扣除物品失败，任务进度未增加。"), false);
            return false;
        }

        boolean justCompleted = progress.add(removed, task.amount);
        if (justCompleted) {
            progress.setLastNotifiedMilestone(100);
            data.markClaimableReminder(System.currentTimeMillis());
        }
        state.saveNow(player.getEntityWorld().getServer());
        player.sendMessage(TextUtil.success(
                "已上交 " + task.target + " x" + removed + "，「" + task.title
                        + "」进度：" + progress.getProgress() + "/" + task.amount + "。"), false);
        if (justCompleted) {
            notifyTaskCompleted(player, task);
        }
        return true;
    }

    public static int submitAll(ServerPlayerEntity player) {
        BountyConfig config = DailyBountyMod.getConfig();
        BountyStateManager state = BountyStateManager.get(player.getEntityWorld().getServer());
        PlayerBountyData data = state.getOrCreatePlayer(player, config);
        List<TaskDefinition> submitTasks = currentTasks(config, data).stream()
                .filter(task -> task.type == TaskType.SUBMIT_ITEM)
                .toList();
        if (submitTasks.isEmpty()) {
            player.sendMessage(
                    TextUtil.info("当前周期没有物品上交任务。"), false);
            return 0;
        }

        int unfinished = 0;
        int completed = 0;
        int affectedTasks = 0;
        Map<String, Long> submittedItems = new LinkedHashMap<>();
        List<String> missingTasks = new ArrayList<>();
        for (TaskDefinition task : submitTasks) {
            TaskProgress progress = data.findProgress(task.id);
            if (progress == null || progress.isCompleted() || progress.isClaimed()) {
                continue;
            }
            unfinished++;
            Item item = resolveSubmitItem(task);
            if (item == null) {
                missingTasks.add(task.title + "（目标配置无效）");
                continue;
            }

            int remaining = task.amount - progress.getProgress();
            int toSubmit = Math.min(remaining, InventoryUtil.count(player, item));
            if (toSubmit > 0) {
                try {
                    int removed = InventoryUtil.remove(player, item, toSubmit);
                    if (removed != toSubmit) {
                        throw new IllegalStateException(
                                "Removed item count did not match requested submission");
                    }
                    boolean justCompleted = progress.add(removed, task.amount);
                    if (justCompleted) {
                        progress.setLastNotifiedMilestone(100);
                        data.markClaimableReminder(System.currentTimeMillis());
                        completed++;
                        notifyTaskCompleted(player, task);
                    }
                    affectedTasks++;
                    submittedItems.merge(task.target, (long) removed, Long::sum);
                } catch (RuntimeException exception) {
                    DailyBountyMod.LOGGER.error(
                            "Could not submit {} for task {} and player {}",
                            task.target, task.id,
                            player.getGameProfile().name(), exception);
                    missingTasks.add(task.title + "（扣除失败）");
                    continue;
                }
            }
            if (!progress.isCompleted()) {
                int stillNeeded = task.amount - progress.getProgress();
                missingTasks.add(task.title + "（" + task.target
                        + "，还差 " + stillNeeded + "）");
            }
        }

        if (unfinished == 0) {
            player.sendMessage(
                    TextUtil.info("当前没有未完成的物品上交任务。"), false);
            return 0;
        }
        if (affectedTasks > 0) {
            state.saveNow(player.getEntityWorld().getServer());
        }

        player.sendMessage(TextUtil.info(
                "批量上交完成：完成 " + completed + " 个任务。"), false);
        if (submittedItems.isEmpty()) {
            player.sendMessage(
                    TextUtil.info("本次没有可提交的目标物品。"), false);
        } else {
            player.sendMessage(TextUtil.success(
                    "已提交：" + formatItemSummary(submittedItems)), false);
        }
        if (!missingTasks.isEmpty()) {
            player.sendMessage(TextUtil.info(
                    "缺少物品：" + String.join("；", missingTasks)), false);
        }
        return affectedTasks;
    }

    public static int reroll(
            ServerPlayerEntity player, boolean rerollDaily, boolean rerollWeekly) {
        BountyConfig config = DailyBountyMod.getConfig();
        if (!config.isPoolMode()) {
            player.sendMessage(
                    TextUtil.info("旧固定任务模式没有随机抽取，无需 reroll。"), false);
            return 1;
        }

        BountyStateManager state = BountyStateManager.get(player.getEntityWorld().getServer());
        state.rerollPlayer(player, config, rerollDaily, rerollWeekly);
        FishingProgressTracker.resetBaseline(player);
        TradeProgressTracker.resetBaseline(player);
        state.saveNow(player.getEntityWorld().getServer());

        String period = rerollDaily && rerollWeekly
                ? "每日和每周" : rerollDaily ? "每日" : "每周";
        player.sendMessage(
                TextUtil.success("已重新抽取" + period + "任务。"), false);
        player.sendMessage(
                TextUtil.info("输入 /bounty board 查看新的悬赏板。"), false);
        return 1;
    }

    private static ClaimOutcome claimInternal(
            ServerPlayerEntity player,
            String taskId,
            BountyConfig config,
            PlayerBountyData data,
            boolean showSuccess,
            String claimMode) {
        TaskDefinition task = findById(currentTasks(config, data), taskId);
        if (task == null) {
            player.sendMessage(
                    TextUtil.error("当前周期没有这个任务：" + taskId), false);
            return ClaimOutcome.failure();
        }

        TaskProgress progress = data.findProgress(taskId);
        int current = progress == null ? 0 : progress.getProgress();
        if (progress == null || !progress.isCompleted()) {
            player.sendMessage(TextUtil.error(
                    "该任务尚未完成，当前进度："
                            + current + "/" + task.amount + "。"), false);
            return ClaimOutcome.failure();
        }
        if (progress.isClaimed()) {
            player.sendMessage(
                    TextUtil.error("该任务奖励已经领取过。"), false);
            return ClaimOutcome.failure();
        }

        List<RewardDefinition> rewards = config.resolveRewards(task);
        if (!RewardService.canGrant(rewards)) {
            DailyBountyMod.LOGGER.error(
                    "Task {} contains an invalid reward; claim was cancelled", task.id);
            player.sendMessage(
                    TextUtil.error("任务奖励配置无效，请联系服务器管理员。"), false);
            return ClaimOutcome.failure();
        }

        List<String> descriptions = RewardService.grant(player, rewards);
        progress.markClaimed();
        boolean weekly = findById(
                currentWeeklyTasks(config, data), task.id) != null;
        int reputation = ReputationService.reputationFor(task, weekly);
        String category = ReputationService.categoryKey(task);
        data.recordClaim(
                reputation, weekly, category);
        long claimTimestamp = System.currentTimeMillis();
        data.markClaimableReminder(claimTimestamp);
        data.addClaimHistory(new ClaimHistoryEntry(
                claimTimestamp,
                task.id,
                task.title,
                weekly ? "weekly" : "daily",
                task.type.name().toLowerCase(Locale.ROOT),
                category,
                reputation,
                historyRewardSummary(descriptions),
                config.getRewardProfile(),
                claimMode,
                weekly ? data.getLastWeeklyKey() : data.getLastDailyDate()));
        if (showSuccess) {
            player.sendMessage(
                    TextUtil.success("已领取「" + task.title + "」奖励："
                            + String.join("，", descriptions)
                            + "；声望 +" + reputation
                            + "，当前声望 " + data.getReputationTotal() + "。"),
                    false);
        }
        return new ClaimOutcome(true, rewards, reputation);
    }

    public static void onEntityKilled(
            ServerPlayerEntity player, LivingEntity killedEntity) {
        Identifier entityId = Registries.ENTITY_TYPE.getId(killedEntity.getType());
        advance(
                player,
                TaskType.KILL_ENTITY,
                task -> matchesEntityTarget(task.target, entityId, killedEntity),
                1);
    }

    public static void onBlockMined(ServerPlayerEntity player, Block block) {
        Identifier blockId = Registries.BLOCK.getId(block);
        advance(
                player,
                TaskType.MINE_BLOCK,
                task -> matchesBlockTarget(task.target, blockId, block),
                1);
    }

    public static void onCropHarvested(
            ServerPlayerEntity player, BlockState state, BlockState stateBelow) {
        if (!HarvestCropRules.isHarvestable(state, stateBelow)) {
            return;
        }
        Block block = state.getBlock();
        Identifier blockId = Registries.BLOCK.getId(block);
        advance(
                player,
                TaskType.HARVEST_CROP,
                task -> matchesBlockTarget(task.target, blockId, block),
                1);
    }

    public static void onFishCaught(ServerPlayerEntity player, int count) {
        advance(
                player,
                TaskType.FISHING,
                task -> "#minecraft:fishes".equals(task.target),
                count);
    }

    public static void onBiomeVisited(
            ServerPlayerEntity player, Identifier biomeId) {
        advance(
                player,
                TaskType.EXPLORE_BIOME,
                task -> task.target.equals(biomeId.toString()),
                1);
    }

    public static void onVillagerTrade(ServerPlayerEntity player, int count) {
        advance(
                player,
                TaskType.VILLAGER_TRADE,
                task -> "any".equals(task.target),
                count);
    }

    /**
     * Experimental in 1.0.0; retained for custom configurations only.
     */
    public static void onItemCollected(
            ServerPlayerEntity player, Item item, int count) {
        Identifier itemId = Registries.ITEM.getId(item);
        advance(
                player,
                TaskType.COLLECT_ITEM,
                task -> matchesItemTarget(task.target, itemId, item),
                count);
    }

    /**
     * Experimental in 1.0.0; retained for custom configurations only.
     */
    public static void onItemCrafted(
            ServerPlayerEntity player, Item item, int count) {
        Identifier itemId = Registries.ITEM.getId(item);
        advance(
                player,
                TaskType.CRAFT_ITEM,
                task -> matchesItemTarget(task.target, itemId, item),
                count);
    }

    private static void advance(
            ServerPlayerEntity player,
            TaskType type,
            Predicate<TaskDefinition> targetMatcher,
            int amount) {
        BountyConfig config = DailyBountyMod.getConfig();
        BountyStateManager state = BountyStateManager.get(player.getEntityWorld().getServer());
        PlayerBountyData data = state.getOrCreatePlayer(player, config);
        boolean changed = false;

        for (TaskDefinition task : currentTasks(config, data)) {
            if (task.type != type || !targetMatcher.test(task)) {
                continue;
            }
            TaskProgress progress = data.findProgress(task.id);
            if (progress == null || progress.isCompleted()) {
                continue;
            }
            boolean justCompleted = progress.add(amount, task.amount);
            changed = true;
            if (justCompleted) {
                progress.setLastNotifiedMilestone(100);
                data.markClaimableReminder(System.currentTimeMillis());
                notifyTaskCompleted(player, task);
            } else {
                notifyMilestone(player, task, progress);
            }
        }

        if (changed) {
            state.markDirty();
        }
    }

    private static PlayerBountyData playerData(
            ServerPlayerEntity player, BountyConfig config) {
        return BountyStateManager.get(player.getEntityWorld().getServer())
                .getOrCreatePlayer(player, config);
    }

    private static List<TaskDefinition> currentTasks(
            BountyConfig config, PlayerBountyData data) {
        List<TaskDefinition> tasks = new ArrayList<>();
        tasks.addAll(currentDailyTasks(config, data));
        tasks.addAll(currentWeeklyTasks(config, data));
        return tasks;
    }

    public static List<TaskDefinition> currentDailyTasks(
            BountyConfig config, PlayerBountyData data) {
        if (!config.isPoolMode()) {
            return config.getDailyCandidates();
        }
        return resolveSelected(
                data.getSelectedDailyTaskIds(), config.getDailyCandidates());
    }

    public static List<TaskDefinition> currentWeeklyTasks(
            BountyConfig config, PlayerBountyData data) {
        if (!config.isPoolMode()) {
            return config.getWeeklyCandidates();
        }
        return resolveSelected(
                data.getSelectedWeeklyTaskIds(), config.getWeeklyCandidates());
    }

    private static List<TaskDefinition> resolveSelected(
            List<String> selectedIds, List<TaskDefinition> candidates) {
        Map<String, TaskDefinition> byId = new LinkedHashMap<>();
        for (TaskDefinition candidate : candidates) {
            byId.put(candidate.id, candidate);
        }
        List<TaskDefinition> result = new ArrayList<>();
        for (String selectedId : selectedIds) {
            TaskDefinition task = byId.get(selectedId);
            if (task != null) {
                result.add(task);
            }
        }
        return result;
    }

    private static TaskDefinition findById(
            List<TaskDefinition> tasks, String taskId) {
        for (TaskDefinition task : tasks) {
            if (task.id.equals(taskId)) {
                return task;
            }
        }
        return null;
    }

    private static Text detailLine(String content) {
        return Text.literal("  " + content).formatted(Formatting.GRAY);
    }

    private static Item resolveSubmitItem(TaskDefinition task) {
        Identifier id = Identifier.tryParse(task.target);
        if (id == null || !Registries.ITEM.containsId(id)) {
            return null;
        }
        return Registries.ITEM.get(id);
    }

    private static void showBoardSection(
            ServerPlayerEntity player,
            String heading,
            String summaryLabel,
            List<TaskDefinition> tasks,
            PlayerBountyData data) {
        player.sendMessage(Text.literal("[" + heading + "]")
                .formatted(Formatting.GOLD, Formatting.BOLD), false);

        int completed = 0;
        int claimable = 0;
        for (TaskDefinition task : tasks) {
            TaskProgress progress = data.findProgress(task.id);
            if (progress != null && progress.isCompleted()) {
                completed++;
                if (!progress.isClaimed()) {
                    claimable++;
                }
            }
        }
        player.sendMessage(Text.literal(
                "  " + summaryLabel + "：完成 " + completed + "/" + tasks.size()
                        + "，可领取 " + claimable)
                .formatted(Formatting.YELLOW), false);

        if (tasks.isEmpty()) {
            player.sendMessage(Text.literal("  当前没有可显示的任务。")
                    .formatted(Formatting.GRAY), false);
            return;
        }

        for (TaskDefinition task : tasks) {
            player.sendMessage(boardTaskLine(task, data.findProgress(task.id)), false);
        }
    }

    private static Text boardTaskLine(TaskDefinition task, TaskProgress progress) {
        int current = progress == null ? 0 : progress.getProgress();
        boolean completed = progress != null && progress.isCompleted();
        boolean claimed = progress != null && progress.isClaimed();
        String state = claimed ? "已领取" : completed ? "可领取" : "进行中";
        Formatting stateColor = claimed ? Formatting.DARK_GRAY
                : completed ? Formatting.GREEN : Formatting.WHITE;

        MutableText line = Text.literal("  [" + state + "]")
                .formatted(stateColor)
                .append(Text.literal("[" + categoryOf(task).displayName() + "] ")
                        .formatted(Formatting.YELLOW))
                .append(Text.literal(task.title + " " + current + "/" + task.amount + " ")
                        .formatted(stateColor))
                .append(commandButton(
                        "[详情]",
                        "/bounty info " + task.id,
                        "点击查看任务详情",
                        Formatting.AQUA));
        if (completed && !claimed) {
            line.append(Text.literal(" "))
                    .append(commandButton(
                            "[领取]",
                            "/bounty claim " + task.id,
                            "点击领取该任务奖励",
                            Formatting.GREEN));
        }
        return line;
    }

    private static MutableText commandButton(
            String label,
            String command,
            String hoverText,
            Formatting color) {
        return Text.literal(label).styled(style -> style
                .withColor(color)
                .withUnderline(true)
                .withClickEvent(new ClickEvent.RunCommand(command))
                .withHoverEvent(new HoverEvent.ShowText(
                        Text.literal(hoverText + "\n" + command)))
                .withInsertion(command));
    }

    private static String taskTypeName(TaskType type) {
        return switch (type) {
            case KILL_ENTITY -> "kill_entity";
            case MINE_BLOCK -> "mine_block";
            case HARVEST_CROP -> "harvest_crop";
            case SUBMIT_ITEM -> "submit_item";
            case FISHING -> "fishing";
            case EXPLORE_BIOME -> "explore_biome";
            case VILLAGER_TRADE -> "villager_trade";
            case COLLECT_ITEM -> "collect_item（experimental）";
            case CRAFT_ITEM -> "craft_item（experimental）";
        };
    }

    private static TaskCategory categoryOf(TaskDefinition task) {
        return task.category == null
                ? TaskCategory.infer(task.type) : task.category;
    }

    private static String formatRewardSummary(
            Map<String, Long> itemTotals, long xpTotal) {
        List<String> parts = new ArrayList<>();
        itemTotals.forEach((item, count) -> parts.add(item + " x" + count));
        if (xpTotal > 0) {
            parts.add("经验值 x" + xpTotal);
        }
        return parts.isEmpty() ? "无" : String.join("，", parts);
    }

    private static String formatItemSummary(Map<String, Long> itemTotals) {
        List<String> parts = new ArrayList<>();
        itemTotals.forEach((item, count) -> parts.add(item + " x" + count));
        return String.join("，", parts);
    }

    private static String historyRewardSummary(List<String> descriptions) {
        if (descriptions == null || descriptions.isEmpty()) {
            return "无奖励";
        }
        List<String> parts = new ArrayList<>();
        for (String description : descriptions) {
            if (description == null || description.isBlank()) {
                continue;
            }
            if (description.startsWith("经验值 x")) {
                parts.add("XP " + description.substring("经验值 x".length()));
            } else {
                parts.add(description.replace(" x", "×"));
            }
        }
        return parts.isEmpty() ? "无奖励" : String.join("，", parts);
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
            default -> "未知周期";
        };
    }

    private static String historyTaskTitle(ClaimHistoryEntry entry) {
        if (!entry.taskTitle().isBlank()) {
            return entry.taskTitle();
        }
        return entry.taskId().isBlank() ? "未知任务" : entry.taskId();
    }

    private static String safeHistoryReward(String rewardSummary) {
        return rewardSummary == null || rewardSummary.isBlank()
                ? "无奖励" : rewardSummary;
    }

    private static String mostCompletedCategory(Map<String, Long> counts) {
        String best = null;
        long bestCount = 0;
        for (String category : ReputationService.CATEGORY_KEYS) {
            long count = counts.getOrDefault(category, 0L);
            if (count > bestCount) {
                best = category;
                bestCount = count;
            }
        }
        return best == null
                ? "暂无" : ReputationService.categoryName(best) + " " + bestCount;
    }

    private static String periodProgressSummary(
            List<TaskDefinition> tasks, PlayerBountyData data) {
        int completed = 0;
        int claimable = 0;
        int claimed = 0;
        for (TaskDefinition task : tasks) {
            TaskProgress progress = data.findProgress(task.id);
            if (progress == null || !progress.isCompleted()) {
                continue;
            }
            completed++;
            if (progress.isClaimed()) {
                claimed++;
            } else {
                claimable++;
            }
        }
        return "完成 " + completed + "/" + tasks.size()
                + "，可领取 " + claimable + "，已领取 " + claimed;
    }

    private static int completedCount(
            List<TaskDefinition> tasks, PlayerBountyData data) {
        int completed = 0;
        for (TaskDefinition task : tasks) {
            TaskProgress progress = data.findProgress(task.id);
            if (progress != null && progress.isCompleted()) {
                completed++;
            }
        }
        return completed;
    }

    private static int claimableCount(
            List<TaskDefinition> tasks, PlayerBountyData data) {
        int claimable = 0;
        for (TaskDefinition task : tasks) {
            TaskProgress progress = data.findProgress(task.id);
            if (progress != null
                    && progress.isCompleted()
                    && !progress.isClaimed()) {
                claimable++;
            }
        }
        return claimable;
    }

    private static String leaderboardName(PlayerBountyData data) {
        String name = data.getLastKnownPlayerName();
        if (name != null && !name.isBlank()) {
            return name;
        }
        String uuid = data.getPlayerId().toString();
        return uuid.substring(0, Math.min(8, uuid.length()));
    }

    private static void notifyTaskCompleted(
            ServerPlayerEntity player, TaskDefinition task) {
        player.sendMessage(TextUtil.taskCompleted(task.title, task.id), false);
    }

    private static void notifyMilestone(
            ServerPlayerEntity player,
            TaskDefinition task,
            TaskProgress progress) {
        int percent = (int) ((long) progress.getProgress() * 100 / task.amount);
        int milestone = (percent / 25) * 25;
        if (milestone >= 25
                && milestone < 100
                && milestone > progress.getLastNotifiedMilestone()) {
            progress.setLastNotifiedMilestone(milestone);
            player.sendMessage(
                    TextUtil.info(task.title + "：" + progress.getProgress()
                            + "/" + task.amount + " (" + milestone + "%)"),
                    false);
        }
    }

    private static boolean matchesEntityTarget(
            String configuredTarget, Identifier actualId, LivingEntity entity) {
        if (!configuredTarget.startsWith("#")) {
            return configuredTarget.equals(actualId.toString());
        }
        String tagId = configuredTarget.substring(1);
        if ("minecraft:hostile".equals(tagId)) {
            return entity instanceof HostileEntity;
        }
        TagKey<EntityType<?>> tag =
                TagKey.of(RegistryKeys.ENTITY_TYPE, Identifier.of(tagId));
        return Registries.ENTITY_TYPE.getEntry(entity.getType()).isIn(tag);
    }

    private static boolean matchesBlockTarget(
            String configuredTarget, Identifier actualId, Block block) {
        if (!configuredTarget.startsWith("#")) {
            return configuredTarget.equals(actualId.toString());
        }
        TagKey<Block> tag = TagKey.of(
                RegistryKeys.BLOCK,
                Identifier.of(configuredTarget.substring(1)));
        return Registries.BLOCK.getEntry(block).isIn(tag);
    }

    private static boolean matchesItemTarget(
            String configuredTarget, Identifier actualId, Item item) {
        if (!configuredTarget.startsWith("#")) {
            return configuredTarget.equals(actualId.toString());
        }
        TagKey<Item> tag = TagKey.of(
                RegistryKeys.ITEM,
                Identifier.of(configuredTarget.substring(1)));
        return Registries.ITEM.getEntry(item).isIn(tag);
    }

    private static void showSection(
            ServerPlayerEntity player,
            String period,
            List<TaskDefinition> tasks,
            PlayerBountyData data) {
        for (TaskDefinition task : tasks) {
            TaskProgress progress = data.findProgress(task.id);
            int current = progress == null ? 0 : progress.getProgress();
            boolean claimed = progress != null && progress.isClaimed();
            player.sendMessage(
                    TextUtil.taskLine(
                            period, task.title, task.id, current, task.amount, claimed),
                    false);
            if (task.type == TaskType.SUBMIT_ITEM
                    && current < task.amount
                    && !claimed) {
                player.sendMessage(Text.literal(
                        "    目标 " + task.target + "；输入 /bounty submit "
                                + task.id + " 提交物品。")
                        .formatted(Formatting.DARK_GRAY), false);
            }
        }
        if (tasks.isEmpty()) {
            player.sendMessage(TextUtil.info(period + "任务列表为空。"), false);
        }
    }

    private record ClaimOutcome(
            boolean success,
            List<RewardDefinition> rewards,
            long reputationAwarded) {
        private static ClaimOutcome failure() {
            return new ClaimOutcome(false, List.of(), 0);
        }
    }

    public record BountySummary(
            int dailyCompleted,
            int dailyTotal,
            int weeklyCompleted,
            int weeklyTotal,
            int claimable) {
    }
}
