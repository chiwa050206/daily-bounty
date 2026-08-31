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
import com.example.dailybounty.util.TextUtil;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.IntConsumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemLore;

/**
 * Read-only server-side 9x6 menu. The client receives the vanilla generic
 * container type; every inventory mutation action is rejected on the server.
 */
public final class BountyMenuScreenHandler
        extends ChestMenu {
    private static final int MENU_SIZE = 54;
    private static final int[] TASK_SLOTS = {
            10, 11, 12, 13, 14, 15, 16,
            19, 20, 21, 22, 23, 24, 25,
            28, 29, 30, 31, 32, 33, 34
    };
    private static final int[] HISTORY_SLOTS =
            {10, 11, 12, 13, 14, 15, 16, 22};
    private static final DateTimeFormatter HISTORY_TIME_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final ServerPlayer player;
    private final SimpleContainer menuInventory;
    private final Map<Integer, IntConsumer> actions = new HashMap<>();
    private Page page = Page.MAIN;
    private boolean detailWeekly;
    private String detailTaskId = "";
    private int historyPage = 1;

    public BountyMenuScreenHandler(
            int syncId,
            Inventory playerInventory,
            ServerPlayer player) {
        this(syncId, playerInventory, player, new SimpleContainer(MENU_SIZE));
    }

    private BountyMenuScreenHandler(
            int syncId,
            Inventory playerInventory,
            ServerPlayer player,
            SimpleContainer inventory) {
        super(MenuType.GENERIC_9x6,
                syncId, playerInventory, inventory, 6);
        this.player = player;
        this.menuInventory = inventory;
        showMain();
    }

    @Override
    public void clicked(
            int slotIndex,
            int button,
            ContainerInput actionType,
            Player clickingPlayer) {
        if (clickingPlayer == player
                && slotIndex >= 0
                && slotIndex < MENU_SIZE
                && actionType == ContainerInput.PICKUP
                && (button == 0 || button == 1)
                && getCarried().isEmpty()) {
            IntConsumer action = actions.get(slotIndex);
            if (action != null) {
                try {
                    action.accept(button);
                } catch (RuntimeException exception) {
                    DailyBountyMod.LOGGER.error(
                            "Could not handle bounty GUI click for {}",
                            player.getGameProfile().name(), exception);
                    player.sendSystemMessage(
                            TextUtil.error("悬赏菜单刷新失败，请重新输入 /bounty gui。"),
                            false);
                    showMain();
                }
            }
        }
        if (player.containerMenu == this) {
            broadcastFullState();
        }
    }

    @Override
    public ItemStack quickMoveStack(Player player, int slot) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean canTakeItemForPickAll(ItemStack stack, Slot slot) {
        return false;
    }

    @Override
    public boolean canDragTo(Slot slot) {
        return false;
    }

    @Override
    public boolean stillValid(Player player) {
        return player == this.player && player.isAlive();
    }

    private void showMain() {
        begin(Page.MAIN);
        TaskService.BountySummary summary =
                TaskService.bountySummary(config(), data());
        PlayerBountyData data = data();
        ReputationService.RankInfo rank =
                ReputationService.rankFor(data.getReputationTotal());

        button(10, Items.BOOK, "每日悬赏", ChatFormatting.GOLD, List.of(
                "完成 " + summary.dailyCompleted() + "/" + summary.dailyTotal(),
                "查看当前每日任务"), ignored -> showTaskList(false));
        button(12, Items.CLOCK, "每周悬赏", ChatFormatting.AQUA, List.of(
                "完成 " + summary.weeklyCompleted() + "/" + summary.weeklyTotal(),
                "查看当前每周任务"), ignored -> showTaskList(true));
        button(14, Items.CHEST, "可领取奖励", ChatFormatting.GREEN, List.of(
                "当前可领取 " + summary.claimable() + " 个",
                "点击查看并领取"), ignored -> showClaimable());
        button(16, Items.MAP, "未完成任务", ChatFormatting.YELLOW, List.of(
                "查看仍在进行中的任务"), ignored -> showTodo());
        button(28, Items.EMERALD, "声望统计", ChatFormatting.GREEN, List.of(
                "等级：" + rank.title(),
                "声望：" + data.getReputationTotal()), ignored -> showStats());
        button(30, Items.PAPER, "领取历史", ChatFormatting.WHITE, List.of(
                "最近保存 " + data.getClaimHistory().size() + " 条",
                "每名玩家最多 50 条"), ignored -> showHistory(1));
        button(32, Items.REDSTONE_TORCH, "提醒设置",
                data.isBountyNotifyEnabled()
                        ? ChatFormatting.GREEN : ChatFormatting.RED,
                List.of("当前提醒："
                        + (data.isBountyNotifyEnabled() ? "开启" : "关闭")),
                ignored -> showNotify());
        button(34, Items.WRITABLE_BOOK, "帮助", ChatFormatting.AQUA, List.of(
                "查看菜单与命令说明"), ignored -> showHelp());
        closeButton(49);
        finish();
    }

    private void showTaskList(boolean weekly) {
        begin(weekly ? Page.WEEKLY : Page.DAILY);
        BountyConfig config = config();
        PlayerBountyData data = data();
        List<TaskDefinition> tasks = weekly
                ? TaskService.currentWeeklyTasks(config, data)
                : TaskService.currentDailyTasks(config, data);

        if (tasks.isEmpty()) {
            info(22, Items.BARRIER, "当前没有任务", ChatFormatting.GRAY,
                    List.of("配置或当前周期没有可显示任务"));
        } else {
            for (int index = 0;
                 index < tasks.size() && index < TASK_SLOTS.length;
                 index++) {
                TaskDefinition task = tasks.get(index);
                int slot = TASK_SLOTS[index];
                TaskProgress progress = data.findProgress(task.id);
                boolean claimable = isClaimable(progress);
                List<String> lore = taskLore(
                        task, progress, weekly, true);
                if (claimable) {
                    lore.add("右键：直接领取奖励");
                }
                button(slot, taskIcon(task), task.title,
                        statusColor(progress), lore, mouseButton -> {
                            if (mouseButton == 1 && isCurrentlyClaimable(task.id)) {
                                TaskService.claim(player, task.id);
                                showTaskList(weekly);
                            } else {
                                showDetail(task.id, weekly);
                            }
                        });
            }
        }
        mainButton(45);
        refreshButton(48, () -> showTaskList(weekly));
        button(50, Items.CHEST, "可领取", ChatFormatting.GREEN,
                List.of("查看全部可领取任务"), ignored -> showClaimable());
        claimAllButton(52, () -> showTaskList(weekly));
        closeButton(53);
        finish();
    }

    private void showDetail(String taskId, boolean weekly) {
        this.detailTaskId = taskId;
        this.detailWeekly = weekly;
        begin(Page.DETAIL);
        BountyConfig config = config();
        PlayerBountyData data = data();
        TaskDefinition task = findCurrentTask(taskId, weekly, config, data);
        if (task == null) {
            player.sendSystemMessage(TextUtil.info(
                    "该任务已因刷新、重抽或重置发生变化，已返回主菜单。"), false);
            showMain();
            return;
        }

        TaskProgress progress = data.findProgress(task.id);
        List<String> details = new ArrayList<>();
        details.add("目标：" + goalDescription(task));
        details.add("周期：" + (weekly ? "每周" : "每日"));
        details.add("分类：" + categoryName(task));
        details.add("类型：" + typeDisplayName(task.type)
                + "（" + task.type.name().toLowerCase() + "）");
        details.add("进度：" + progressText(task, progress));
        details.add("状态：" + statusName(progress));
        details.add("声望：+" + ReputationService.reputationFor(task, weekly));
        details.add("奖励：" + rewardSummary(config, task));
        details.add(rewardSource(config, task));
        details.add("目标 ID：" + task.target);
        details.add("taskId：" + task.id);
        info(22, taskIcon(task), task.title, statusColor(progress), details);

        if (isClaimable(progress)) {
            button(31, Items.EMERALD, "领取奖励", ChatFormatting.GREEN,
                    List.of("复用 /bounty claim " + task.id),
                    ignored -> {
                        TaskService.claim(player, task.id);
                        showDetail(task.id, weekly);
                    });
        } else if (progress != null
                && !progress.isCompleted()
                && task.type == TaskType.SUBMIT_ITEM) {
            button(31, Items.HOPPER, "提交物品", ChatFormatting.YELLOW, List.of(
                    "提交背包中的目标物品",
                    "最多提交任务剩余需求"), ignored -> {
                        TaskService.submit(player, task.id, null);
                        showDetail(task.id, weekly);
                    });
        } else if (progress != null && !progress.isCompleted()) {
            info(31, Items.PAPER, "完成方式", ChatFormatting.YELLOW,
                    List.of("通过对应游戏行为推进任务"));
        }

        button(45, Items.ARROW, "返回任务列表", ChatFormatting.YELLOW,
                List.of(), ignored -> showTaskList(weekly));
        mainButton(46);
        refreshButton(49, () -> showDetail(task.id, weekly));
        closeButton(53);
        finish();
    }

    private void showClaimable() {
        begin(Page.CLAIMABLE);
        BountyConfig config = config();
        PlayerBountyData data = data();
        List<PeriodTask> claimable = allCurrentTasks(config, data).stream()
                .filter(entry -> isClaimable(
                        data.findProgress(entry.task().id)))
                .toList();
        if (claimable.isEmpty()) {
            info(22, Items.CHEST, "暂无可领取奖励", ChatFormatting.GRAY,
                    List.of("完成任务后可在这里领取"));
        } else {
            for (int index = 0;
                 index < claimable.size() && index < TASK_SLOTS.length;
                 index++) {
                PeriodTask entry = claimable.get(index);
                TaskDefinition task = entry.task();
                button(TASK_SLOTS[index], Items.EMERALD, task.title,
                        ChatFormatting.GREEN, List.of(
                                "周期：" + (entry.weekly() ? "每周" : "每日"),
                                "分类：" + categoryName(task),
                                "声望：+" + ReputationService.reputationFor(
                                        task, entry.weekly()),
                                "奖励：" + rewardSummary(config, task),
                                "点击领取"), ignored -> {
                            TaskService.claim(player, task.id);
                            showClaimable();
                        });
            }
        }
        mainButton(45);
        refreshButton(49, this::showClaimable);
        claimAllButton(52, this::showClaimable);
        closeButton(53);
        finish();
    }

    private void showTodo() {
        begin(Page.TODO);
        BountyConfig config = config();
        PlayerBountyData data = data();
        List<PeriodTask> todo = allCurrentTasks(config, data).stream()
                .filter(entry -> {
                    TaskProgress progress = data.findProgress(entry.task().id);
                    return progress == null || !progress.isCompleted();
                })
                .toList();
        if (todo.isEmpty()) {
            info(22, Items.STAINED_GLASS_PANE.lime(),
                    "没有未完成任务", ChatFormatting.GREEN,
                    List.of("可前往“可领取奖励”页面检查奖励"));
        } else {
            for (int index = 0;
                 index < todo.size() && index < TASK_SLOTS.length;
                 index++) {
                PeriodTask entry = todo.get(index);
                TaskDefinition task = entry.task();
                TaskProgress progress = data.findProgress(task.id);
                button(TASK_SLOTS[index], taskIcon(task), task.title,
                        ChatFormatting.YELLOW, List.of(
                                "周期：" + (entry.weekly() ? "每周" : "每日"),
                                "分类：" + categoryName(task),
                                "进度：" + progressText(task, progress),
                                "taskId：" + task.id,
                                "点击查看详情"), ignored ->
                                showDetail(task.id, entry.weekly()));
            }
        }
        mainButton(45);
        refreshButton(49, this::showTodo);
        button(52, Items.CHEST, "可领取奖励", ChatFormatting.GREEN,
                List.of(), ignored -> showClaimable());
        closeButton(53);
        finish();
    }

    private void showStats() {
        begin(Page.STATS);
        PlayerBountyData data = data();
        ReputationService.RankInfo rank =
                ReputationService.rankFor(data.getReputationTotal());
        String next = rank.isHighest()
                ? "已达到最高等级"
                : rank.nextTitle() + "（还需 "
                        + rank.remaining(data.getReputationTotal()) + "）";
        info(11, Items.EMERALD, "悬赏等级", ChatFormatting.GREEN, List.of(
                "当前等级：" + rank.title(),
                "当前声望：" + data.getReputationTotal(),
                "下一等级：" + next));
        info(13, Items.BOOK, "完成统计", ChatFormatting.GOLD, List.of(
                "总完成：" + data.getTotalCompleted(),
                "每日：" + data.getDailyCompletedTotal(),
                "每周：" + data.getWeeklyCompletedTotal(),
                "挑战：" + data.getChallengeCompletedTotal()));
        info(15, Items.PAPER, "最常完成分类", ChatFormatting.AQUA,
                List.of(mostCompletedCategory(data)));
        info(31, Items.WRITABLE_BOOK, "完整文字统计", ChatFormatting.WHITE,
                List.of("输入 /bounty stats 查看全部分类"));
        mainButton(45);
        button(49, Items.PAPER, "打开领取历史", ChatFormatting.WHITE,
                List.of(), ignored -> showHistory(1));
        closeButton(53);
        finish();
    }

    private void showHistory(int requestedPage) {
        this.historyPage = requestedPage;
        begin(Page.HISTORY);
        List<ClaimHistoryEntry> history = data().getClaimHistory();
        int totalPages = Math.max(1, (history.size() + 7) / 8);
        historyPage = Math.max(1, Math.min(requestedPage, totalPages));
        if (history.isEmpty()) {
            info(22, Items.PAPER, "暂无领取历史", ChatFormatting.GRAY,
                    List.of("成功领取奖励后会显示在这里"));
        } else {
            int start = (historyPage - 1) * 8;
            int end = Math.min(start + 8, history.size());
            for (int index = start; index < end; index++) {
                ClaimHistoryEntry entry = history.get(index);
                info(HISTORY_SLOTS[index - start], Items.PAPER,
                        entry.taskTitle().isBlank()
                                ? entry.taskId() : entry.taskTitle(),
                        ChatFormatting.WHITE, List.of(
                                "时间：" + formatHistoryTime(
                                        entry.timestampMillis()),
                                "周期：" + periodName(entry.period()),
                                "分类：" + ReputationService.categoryName(
                                        entry.category()),
                                "声望：+" + entry.reputationGained(),
                                "奖励：" + safeText(
                                        entry.rewardSummary(), "无奖励")));
            }
        }
        if (historyPage > 1) {
            button(45, Items.ARROW, "上一页", ChatFormatting.YELLOW,
                    List.of((historyPage - 1) + "/" + totalPages),
                    ignored -> showHistory(historyPage - 1));
        }
        mainButton(48);
        closeButton(49);
        if (historyPage < totalPages) {
            button(53, Items.ARROW, "下一页", ChatFormatting.YELLOW,
                    List.of((historyPage + 1) + "/" + totalPages),
                    ignored -> showHistory(historyPage + 1));
        }
        finish();
    }

    private void showNotify() {
        begin(Page.NOTIFY);
        PlayerBountyData data = data();
        info(22, Items.REDSTONE_TORCH, "悬赏提醒",
                data.isBountyNotifyEnabled()
                        ? ChatFormatting.GREEN : ChatFormatting.RED,
                List.of(
                        "当前：" + (data.isBountyNotifyEnabled()
                                ? "开启" : "关闭"),
                        "登录后显示任务摘要",
                        "未领取奖励采用 10 分钟冷却提醒",
                        "日/周周期刷新时提醒一次"));
        button(29, Items.DYE.lime(), "开启提醒", ChatFormatting.GREEN,
                List.of(), ignored -> {
                    TaskService.setNotifyEnabled(player, true);
                    showNotify();
                });
        button(33, Items.DYE.red(), "关闭提醒", ChatFormatting.RED,
                List.of(), ignored -> {
                    TaskService.setNotifyEnabled(player, false);
                    showNotify();
                });
        mainButton(49);
        closeButton(53);
        finish();
    }

    private void showHelp() {
        begin(Page.HELP);
        info(10, Items.BOOK, "基本玩法", ChatFormatting.GOLD, List.of(
                "完成每日与每周任务",
                "完成后领取奖励、声望并写入历史"));
        info(12, Items.CHEST, "领取奖励", ChatFormatting.GREEN, List.of(
                "/bounty claimall 领取全部",
                "菜单领取复用相同安全逻辑"));
        info(14, Items.WRITABLE_BOOK, "菜单与聊天版", ChatFormatting.AQUA,
                List.of(
                        "/bounty gui 打开本菜单",
                        "/bounty board 打开聊天悬赏板"));
        info(16, Items.EMERALD, "统计与历史", ChatFormatting.GREEN, List.of(
                "/bounty stats 查看完整统计",
                "/bounty history 查看文字历史"));
        mainButton(45);
        closeButton(53);
        finish();
    }

    private void refreshCurrentPage() {
        switch (page) {
            case MAIN -> showMain();
            case DAILY -> showTaskList(false);
            case WEEKLY -> showTaskList(true);
            case DETAIL -> showDetail(detailTaskId, detailWeekly);
            case CLAIMABLE -> showClaimable();
            case TODO -> showTodo();
            case STATS -> showStats();
            case HISTORY -> showHistory(historyPage);
            case NOTIFY -> showNotify();
            case HELP -> showHelp();
        }
    }

    private void begin(Page nextPage) {
        page = nextPage;
        actions.clear();
        menuInventory.clearContent();
    }

    private void finish() {
        broadcastChanges();
    }

    private void button(
            int slot,
            Item icon,
            String name,
            ChatFormatting color,
            List<String> lore,
            IntConsumer action) {
        menuInventory.setItem(slot, displayStack(icon, name, color, lore));
        actions.put(slot, action);
    }

    private void info(
            int slot,
            Item icon,
            String name,
            ChatFormatting color,
            List<String> lore) {
        menuInventory.setItem(slot, displayStack(icon, name, color, lore));
    }

    private ItemStack displayStack(
            Item icon,
            String name,
            ChatFormatting color,
            List<String> lore) {
        ItemStack stack = new ItemStack(icon);
        stack.set(DataComponents.CUSTOM_NAME,
                Component.literal(name)
                        .withStyle(color)
                        .withStyle(style -> style.withItalic(false)));
        List<Component> loreLines = lore.stream()
                .filter(line -> line != null && !line.isBlank())
                .<Component>map(line -> Component.literal(line)
                        .withStyle(ChatFormatting.GRAY)
                        .withStyle(style -> style.withItalic(false)))
                .toList();
        if (!loreLines.isEmpty()) {
            stack.set(DataComponents.LORE, new ItemLore(loreLines));
        }
        return stack;
    }

    private void mainButton(int slot) {
        button(slot, Items.NETHER_STAR, "返回主菜单", ChatFormatting.AQUA,
                List.of(), ignored -> showMain());
    }

    private void refreshButton(int slot, Runnable refresh) {
        button(slot, Items.SUNFLOWER, "刷新", ChatFormatting.YELLOW,
                List.of("重新读取当前任务状态"),
                ignored -> refresh.run());
    }

    private void claimAllButton(int slot, Runnable afterClaim) {
        button(slot, Items.EMERALD_BLOCK, "领取全部", ChatFormatting.GREEN,
                List.of("复用 /bounty claimall"), ignored -> {
                    TaskService.claimAll(player);
                    afterClaim.run();
                });
    }

    private void closeButton(int slot) {
        button(slot, Items.BARRIER, "关闭", ChatFormatting.RED,
                List.of(), ignored -> player.closeContainer());
    }

    private BountyConfig config() {
        return DailyBountyMod.getConfig();
    }

    private PlayerBountyData data() {
        return BountyStateManager.get(player.level().getServer())
                .getOrCreatePlayer(player, config());
    }

    private List<PeriodTask> allCurrentTasks(
            BountyConfig config, PlayerBountyData data) {
        List<PeriodTask> result = new ArrayList<>();
        TaskService.currentDailyTasks(config, data)
                .forEach(task -> result.add(new PeriodTask(task, false)));
        TaskService.currentWeeklyTasks(config, data)
                .forEach(task -> result.add(new PeriodTask(task, true)));
        return result;
    }

    private TaskDefinition findCurrentTask(
            String taskId,
            boolean weekly,
            BountyConfig config,
            PlayerBountyData data) {
        List<TaskDefinition> tasks = weekly
                ? TaskService.currentWeeklyTasks(config, data)
                : TaskService.currentDailyTasks(config, data);
        return tasks.stream()
                .filter(task -> task.id.equals(taskId))
                .findFirst()
                .orElse(null);
    }

    private boolean isCurrentlyClaimable(String taskId) {
        TaskProgress progress = data().findProgress(taskId);
        return isClaimable(progress);
    }

    private static boolean isClaimable(TaskProgress progress) {
        return progress != null
                && progress.isCompleted()
                && !progress.isClaimed();
    }

    private static String statusName(TaskProgress progress) {
        if (progress != null && progress.isClaimed()) {
            return "已领取";
        }
        if (progress != null && progress.isCompleted()) {
            return "可领取";
        }
        return "进行中";
    }

    private static ChatFormatting statusColor(TaskProgress progress) {
        if (progress != null && progress.isClaimed()) {
            return ChatFormatting.DARK_GRAY;
        }
        if (progress != null && progress.isCompleted()) {
            return ChatFormatting.GREEN;
        }
        return ChatFormatting.YELLOW;
    }

    private static String progressText(
            TaskDefinition task, TaskProgress progress) {
        return (progress == null ? 0 : progress.getProgress())
                + "/" + task.amount;
    }

    private static List<String> taskLore(
            TaskDefinition task,
            TaskProgress progress,
            boolean weekly,
            boolean includeClickHelp) {
        List<String> lore = new ArrayList<>();
        lore.add("目标：" + goalDescription(task));
        lore.add("分类：" + categoryName(task));
        lore.add("类型：" + typeDisplayName(task.type));
        lore.add("状态：" + statusName(progress));
        lore.add("进度：" + progressText(task, progress));
        lore.add("声望：+" + ReputationService.reputationFor(task, weekly));
        lore.add("奖励：" + rewardSummary(DailyBountyMod.getConfig(), task));
        lore.add("taskId：" + task.id);
        if (includeClickHelp) {
            lore.add("左键：查看详情");
        }
        return lore;
    }

    private static String categoryName(TaskDefinition task) {
        return ReputationService.categoryName(
                ReputationService.categoryKey(task));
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
            case FISHING -> "钓到 " + task.amount + " 条鱼";
            case EXPLORE_BIOME -> "前往 " + task.target + " 群系";
            case VILLAGER_TRADE -> "完成 " + task.amount + " 次交易";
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

    private static Item taskIcon(TaskDefinition task) {
        if ("challenge".equals(ReputationService.categoryKey(task))) {
            return Items.DIAMOND_SWORD;
        }
        return switch (task.type) {
            case KILL_ENTITY -> Items.IRON_SWORD;
            case MINE_BLOCK -> Items.IRON_PICKAXE;
            case HARVEST_CROP -> Items.WHEAT;
            case SUBMIT_ITEM -> Items.HOPPER;
            case FISHING -> Items.FISHING_ROD;
            case EXPLORE_BIOME -> Items.MAP;
            case VILLAGER_TRADE -> Items.EMERALD;
            case COLLECT_ITEM, CRAFT_ITEM -> Items.PAPER;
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
                parts.add(reward.item + "×" + reward.count);
            } else {
                parts.add("XP " + reward.amount);
            }
        }
        return parts.isEmpty() ? "无奖励" : String.join("，", parts);
    }

    private static String rewardSource(
            BountyConfig config, TaskDefinition task) {
        if (task.rewards != null && !task.rewards.isEmpty()) {
            return "奖励来源：任务内 direct rewards";
        }
        return "奖励来源：profile " + config.getRewardProfile()
                + " / pool " + safeText(task.rewardPool, "未设置");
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
                ? "暂无" : ReputationService.categoryName(best)
                        + "（" + bestCount + "）";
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

    private static String periodName(String period) {
        return switch (period) {
            case "daily" -> "每日";
            case "weekly" -> "每周";
            default -> "未知";
        };
    }

    private static String safeText(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value;
    }

    private enum Page {
        MAIN,
        DAILY,
        WEEKLY,
        DETAIL,
        CLAIMABLE,
        TODO,
        STATS,
        HISTORY,
        NOTIFY,
        HELP
    }

    private record PeriodTask(TaskDefinition task, boolean weekly) {
    }
}
