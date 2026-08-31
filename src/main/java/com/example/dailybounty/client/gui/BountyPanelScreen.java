package com.example.dailybounty.client.gui;

import com.example.dailybounty.DailyBountyMod;
import com.example.dailybounty.gui.BountyGuiSnapshot;
import com.example.dailybounty.network.BountyGuiNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Lightweight custom bounty panel. It is intentionally a display/action layer:
 * all authoritative operations still run on the server through TaskService.
 */
public final class BountyPanelScreen extends Screen {
    private static final Identifier PANEL_TEXTURE =
            Identifier.fromNamespaceAndPath(DailyBountyMod.MOD_ID, "textures/gui/bounty_panel.png");
    private static final Identifier BUTTON_TEXTURE =
            Identifier.fromNamespaceAndPath(DailyBountyMod.MOD_ID, "textures/gui/bounty_button.png");
    private static final Identifier ICONS_TEXTURE =
            Identifier.fromNamespaceAndPath(DailyBountyMod.MOD_ID, "textures/gui/bounty_icons.png");

    private static final int PANEL_WIDTH = 420;
    private static final int PANEL_HEIGHT = 260;
    private static final int NAV_WIDTH = 86;
    private static final int HEADER_HEIGHT = 34;
    private static final int BOTTOM_HEIGHT = 28;
    private static final int TASK_CARD_HEIGHT = 43;
    private static final int TASK_CARD_STEP = 47;
    private static final int SCROLL_STEP = 32;
    private static final int HISTORY_PAGE_SIZE = 5;
    private static final int TEXT = 0xFFE9D8B3;
    private static final int MUTED = 0xFFB8A27A;
    private static final int DARK = 0xFF2B170D;
    private static final int GOLD = 0xFFFFD36A;
    private static final int GREEN = 0xFF65D889;
    private static final int TEAL = 0xFF54D6B1;
    private static final int RED = 0xFFFF6B5D;
    private static final int GRAY = 0xFF8F8677;
    private static final int CARD = 0x88432B18;
    private static final int CARD_DARK = 0x66301B0E;
    private static final Pattern XP_REWARD_PATTERN =
            Pattern.compile("(?i)^(?:xp|experience|经验值?|经验)\\s*[x×:]?\\s*(\\d+)$");
    private static final Pattern ITEM_REWARD_PATTERN =
            Pattern.compile("^(.+?)\\s*[x×]\\s*(\\d+)$");
    private static final Map<String, String> ITEM_NAMES = Map.ofEntries(
            Map.entry("minecraft:iron_ingot", "铁锭"),
            Map.entry("minecraft:gold_ingot", "金锭"),
            Map.entry("minecraft:emerald", "绿宝石"),
            Map.entry("minecraft:diamond", "钻石"),
            Map.entry("minecraft:redstone", "红石"),
            Map.entry("minecraft:lapis_lazuli", "青金石"),
            Map.entry("minecraft:coal", "煤炭"),
            Map.entry("minecraft:torch", "火把"),
            Map.entry("minecraft:arrow", "箭"),
            Map.entry("minecraft:bread", "面包"),
            Map.entry("minecraft:cooked_beef", "熟牛排"),
            Map.entry("minecraft:cooked_porkchop", "熟猪排"),
            Map.entry("minecraft:cooked_chicken", "熟鸡肉"),
            Map.entry("minecraft:cooked_mutton", "熟羊肉"),
            Map.entry("minecraft:golden_carrot", "金胡萝卜"),
            Map.entry("minecraft:bone_meal", "骨粉"),
            Map.entry("minecraft:oak_log", "橡木原木"),
            Map.entry("minecraft:spruce_log", "云杉原木"),
            Map.entry("minecraft:birch_log", "白桦原木"),
            Map.entry("minecraft:jungle_log", "丛林原木"),
            Map.entry("minecraft:acacia_log", "金合欢原木"),
            Map.entry("minecraft:dark_oak_log", "深色橡木原木"),
            Map.entry("minecraft:mangrove_log", "红树原木"),
            Map.entry("minecraft:cherry_log", "樱花原木"),
            Map.entry("minecraft:stone", "石头"),
            Map.entry("minecraft:cobblestone", "圆石"),
            Map.entry("minecraft:wheat", "小麦"),
            Map.entry("minecraft:wheat_seeds", "小麦种子"),
            Map.entry("minecraft:carrot", "胡萝卜"),
            Map.entry("minecraft:potato", "马铃薯"),
            Map.entry("minecraft:beetroot", "甜菜根"),
            Map.entry("minecraft:pumpkin", "南瓜"),
            Map.entry("minecraft:melon_slice", "西瓜片"),
            Map.entry("minecraft:rotten_flesh", "腐肉"),
            Map.entry("minecraft:string", "线"),
            Map.entry("minecraft:leather", "皮革"),
            Map.entry("minecraft:paper", "纸"),
            Map.entry("minecraft:book", "书")
    );

    private BountyGuiSnapshot snapshot;
    private Page page = Page.OVERVIEW;
    private BountyGuiSnapshot.TaskEntry detailTask;
    private Page detailBackPage = Page.DAILY;
    private int historyPage = 1;
    private int dailyScrollOffset;
    private int weeklyScrollOffset;
    private int claimableScrollOffset;
    private int todoScrollOffset;
    private int clickClipLeft = Integer.MIN_VALUE;
    private int clickClipTop = Integer.MIN_VALUE;
    private int clickClipRight = Integer.MAX_VALUE;
    private int clickClipBottom = Integer.MAX_VALUE;
    private final List<ClickArea> clickAreas = new ArrayList<>();

    public BountyPanelScreen(BountyGuiSnapshot snapshot) {
        super(Component.literal("每日悬赏"));
        this.snapshot = snapshot;
    }

    public void updateSnapshot(BountyGuiSnapshot snapshot) {
        this.snapshot = snapshot;
        if (detailTask != null) {
            detailTask = allTasks().stream()
                    .filter(task -> task.id().equals(detailTask.id()))
                    .findFirst()
                    .orElse(null);
            if (detailTask == null) {
                page = Page.OVERVIEW;
            }
        }
        clampAllScrollOffsets();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) {
        context.fill(0, 0, this.width, this.height, 0xA0000000);
        clickAreas.clear();

        int x = left();
        int y = top();
        int panelWidth = panelWidth();
        int panelHeight = panelHeight();
        drawPanel(context, x, y);
        drawHeader(context, x, y);
        drawNav(context, x, y);

        int contentX = x + NAV_WIDTH + 14;
        int contentY = y + HEADER_HEIGHT + 10;
        int contentW = Math.max(80, panelWidth - NAV_WIDTH - 28);
        int contentH = Math.max(40, panelHeight - HEADER_HEIGHT - BOTTOM_HEIGHT - 18);
        clampAllScrollOffsets();
        context.enableScissor(
                contentX - 2,
                contentY - 2,
                contentX + contentW + 2,
                contentY + contentH + 2);
        try {
            switch (page) {
                case OVERVIEW -> drawOverview(context, contentX, contentY, contentW);
                case DAILY -> drawTaskList(context, contentX, contentY, contentW, contentH,
                        snapshot.dailyTasks(), "每日任务");
                case WEEKLY -> drawTaskList(context, contentX, contentY, contentW, contentH,
                        snapshot.weeklyTasks(), "每周任务");
                case DETAIL -> drawDetail(context, contentX, contentY, contentW);
                case CLAIMABLE -> drawClaimable(context, contentX, contentY, contentW, contentH);
                case TODO -> drawTodo(context, contentX, contentY, contentW, contentH);
                case STATS -> drawStats(context, contentX, contentY, contentW);
                case HISTORY -> drawHistory(context, contentX, contentY, contentW);
                case NOTIFY -> drawNotify(context, contentX, contentY, contentW);
                case HELP -> drawHelp(context, contentX, contentY, contentW);
            }
        } finally {
            context.disableScissor();
        }
        drawBottomBar(context, x, y);
        drawHover(context, mouseX, mouseY);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent click, boolean doubled) {
        if (click.button() != 0) {
            return super.mouseClicked(click, doubled);
        }
        for (int index = clickAreas.size() - 1; index >= 0; index--) {
            ClickArea area = clickAreas.get(index);
            if (area.contains(click.x(), click.y())) {
                area.action().run();
                return true;
            }
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean mouseScrolled(
            double mouseX,
            double mouseY,
            double horizontalAmount,
            double verticalAmount) {
        if (!isScrollableTaskPage(page) || !isMouseOverTaskViewport(mouseX, mouseY)) {
            return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
        }

        int maxScroll = maxScrollOffset(
                taskListContentHeight(tasksForPage(page)), taskViewportHeight());
        if (maxScroll <= 0) {
            return false;
        }

        int delta = (int) Math.round(-verticalAmount * SCROLL_STEP);
        if (delta == 0 && verticalAmount != 0.0D) {
            delta = verticalAmount > 0.0D ? -SCROLL_STEP : SCROLL_STEP;
        }
        setScrollOffset(page,
                Math.max(0, Math.min(maxScroll, getScrollOffset(page) + delta)));
        return true;
    }

    private void drawPanel(GuiGraphicsExtractor context, int x, int y) {
        int panelWidth = panelWidth();
        int panelHeight = panelHeight();
        // Draw the panel in unscaled pieces. Stretching the 256x256 source to
        // 420x260 made the pixel-art background blurry on several GUI scales.
        context.fill(x, y, x + panelWidth, y + panelHeight, 0xFF211209);
        tileTexture(context, PANEL_TEXTURE,
                x + 16, y + 16, panelWidth - 32, panelHeight - 32,
                80, 80, 16, 16, 256, 256);
        tileTexture(context, PANEL_TEXTURE,
                x + 16, y, panelWidth - 32, 16,
                32, 8, 16, 16, 256, 256);
        tileTexture(context, PANEL_TEXTURE,
                x + 16, y + panelHeight - 16, panelWidth - 32, 16,
                32, 224, 16, 16, 256, 256);
        tileTexture(context, PANEL_TEXTURE,
                x, y + 16, 16, panelHeight - 32,
                0, 32, 16, 16, 256, 256);
        tileTexture(context, PANEL_TEXTURE,
                x + panelWidth - 16, y + 16, 16, panelHeight - 32,
                224, 32, 16, 16, 256, 256);
        drawTexture(context, PANEL_TEXTURE, x, y,
                0, 0, 16, 16, 256, 256);
        drawTexture(context, PANEL_TEXTURE, x + panelWidth - 16, y,
                240, 0, 16, 16, 256, 256);
        drawTexture(context, PANEL_TEXTURE, x, y + panelHeight - 16,
                0, 240, 16, 16, 256, 256);
        drawTexture(context, PANEL_TEXTURE,
                x + panelWidth - 16, y + panelHeight - 16,
                240, 240, 16, 16, 256, 256);
        context.fill(x + 10, y + 10, x + panelWidth - 10,
                y + panelHeight - 10, 0xAA1E1008);
        context.fill(x + NAV_WIDTH + 6, y + HEADER_HEIGHT,
                x + NAV_WIDTH + 8, y + panelHeight - 14, 0x884B2E15);
    }

    private void drawHeader(GuiGraphicsExtractor context, int x, int y) {
        int panelWidth = panelWidth();
        drawText(context, "每日悬赏 / Daily Bounty", x + 18, y + 12, GOLD);
        String rank = snapshot.rankTitle() + "  声望 " + snapshot.reputationTotal();
        drawRightText(context, rank, x + panelWidth - 44, y + 12, TEAL);
        smallButton(context, x + panelWidth - 28, y + 8, 18, 18,
                "×", RED, "关闭", () -> {
                    if (minecraft != null) {
                        minecraft.gui.setScreen(null);
                    }
                });
    }

    private void drawNav(GuiGraphicsExtractor context, int x, int y) {
        int navX = x + 13;
        int navY = y + HEADER_HEIGHT + 9;
        int navWidth = 68;
        int navHeight = 17;
        Page[] pages = {
                Page.OVERVIEW, Page.DAILY, Page.WEEKLY, Page.CLAIMABLE,
                Page.TODO, Page.STATS, Page.HISTORY, Page.NOTIFY, Page.HELP
        };
        for (int index = 0; index < pages.length; index++) {
            Page navPage = pages[index];
            int rowY = navY + index * 20;
            boolean selected = page == navPage;
            context.fill(navX, rowY, navX + navWidth, rowY + navHeight,
                    selected ? 0xB07A4D1E : 0x5A2C1A0D);
            context.fill(navX, rowY + navHeight - 1,
                    navX + navWidth, rowY + navHeight,
                    selected ? 0xBBFFD36A : 0x553F2712);
            context.fill(navX, rowY, navX + 2, rowY + navHeight,
                    selected ? 0xCCFFD36A : 0x443F2712);
            drawText(context, navPage.label(), navX + 8, rowY + 5,
                    selected ? GOLD : MUTED);
            addClick(navX, rowY, navWidth, navHeight,
                    "切换到 " + navPage.label(),
                    () -> {
                        page = navPage;
                        detailTask = null;
                    });
        }
    }

    private void drawOverview(GuiGraphicsExtractor context, int x, int y, int width) {
        drawSectionTitle(context, "总览", x, y);
        int gap = 8;
        int cardWidth = (width - gap * 2) / 3;
        drawStatCard(context, x, y + 20, cardWidth, "今日任务",
                snapshot.dailyCompleted() + "/" + snapshot.dailyTotal(), GOLD);
        drawStatCard(context, x + cardWidth + gap, y + 20, cardWidth, "本周任务",
                snapshot.weeklyCompleted() + "/" + snapshot.weeklyTotal(), TEAL);
        drawStatCard(context, x + (cardWidth + gap) * 2, y + 20, cardWidth, "可领取",
                String.valueOf(snapshot.claimable()), GREEN);

        drawClippedText(context, "等级：" + snapshot.rankTitle(),
                x, y + 70, width, TEXT);
        String next = snapshot.highestRank()
                ? "下一等级：已达到最高等级"
                : "下一等级：" + snapshot.nextRankTitle()
                + "（还差 " + snapshot.nextRankRemaining() + " 声望）";
        drawClippedText(context, next, x, y + 82, width, MUTED);

        drawNextStep(context, x, y + 98, width);

        drawText(context, "最近记录", x, y + 164, GOLD);
        if (snapshot.history().isEmpty()) {
            drawClippedText(context, "暂无领取历史，完成并领取悬赏后会显示在这里。",
                    x, y + 178, width, GRAY);
        } else {
            for (int index = 0; index < Math.min(2, snapshot.history().size()); index++) {
                BountyGuiSnapshot.HistoryEntry entry = snapshot.history().get(index);
                drawClippedText(context, entry.time() + "  " + entry.title()
                        + "  +" + entry.reputation() + " 声望",
                        x, y + 178 + index * 12, width, MUTED);
            }
        }
    }

    private void drawNextStep(GuiGraphicsExtractor context, int x, int y, int width) {
        context.fill(x, y, x + width, y + 54, 0x70432B18);
        context.fill(x, y, x + 3, y + 54,
                snapshot.claimable() > 0 ? GREEN : GOLD);

        int unfinished = unfinishedTasks();
        if (snapshot.claimable() > 0) {
            drawText(context, "下一步：有 " + snapshot.claimable()
                    + " 个奖励可领取", x + 10, y + 8, GREEN);
            drawClippedText(context, "先领取奖励，再继续推进新的悬赏。",
                    x + 10, y + 21, width - 20, MUTED);
            panelButton(context, x + 10, y + 32, 76, 17,
                    "领取全部", GREEN, "领取全部可领取奖励",
                    () -> sendAction("claim_all", ""), ButtonStyle.PRIMARY);
            panelButton(context, x + 94, y + 32, 62, 17,
                    "可领取", TEXT, "查看可领取奖励",
                    () -> page = Page.CLAIMABLE, ButtonStyle.NORMAL);
            return;
        }

        if (unfinished > 0) {
            drawText(context, "下一步：继续完成今日/本周悬赏",
                    x + 10, y + 8, GOLD);
            drawClippedText(context, "还有 " + unfinished
                    + " 个任务未完成，打开列表查看目标和奖励。",
                    x + 10, y + 21, width - 20, MUTED);
            panelButton(context, x + 10, y + 32, 76, 17,
                    "每日任务", GOLD, "查看今日悬赏",
                    () -> page = Page.DAILY, ButtonStyle.NORMAL);
            panelButton(context, x + 94, y + 32, 76, 17,
                    "每周任务", TEAL, "查看本周悬赏",
                    () -> page = Page.WEEKLY, ButtonStyle.NORMAL);
            return;
        }

        drawText(context, "下一步：今日悬赏已完成", x + 10, y + 8, TEAL);
        drawClippedText(context, "可以查看领取历史，或等待 daily / weekly 刷新。",
                x + 10, y + 21, width - 20, MUTED);
        panelButton(context, x + 10, y + 32, 62, 17,
                "历史", TEXT, "查看领取记录",
                () -> page = Page.HISTORY, ButtonStyle.NORMAL);
        panelButton(context, x + 80, y + 32, 62, 17,
                "统计", TEXT, "查看声望统计",
                () -> page = Page.STATS, ButtonStyle.SECONDARY);
    }

    private void drawTaskList(
            GuiGraphicsExtractor context,
            int x,
            int y,
            int width,
            int contentHeight,
            List<BountyGuiSnapshot.TaskEntry> tasks,
            String title) {
        drawSectionTitle(context, title, x, y);
        if (tasks.isEmpty()) {
            drawEmpty(context, x, y + 36, "当前没有可显示任务。");
            return;
        }
        drawScrollableTasks(context, x, y + 20, width,
                Math.max(24, contentHeight - 20), tasks, page, TaskCardMode.LIST);
    }

    private void drawTaskCard(
            GuiGraphicsExtractor context,
            int x,
            int y,
            int width,
            int height,
            BountyGuiSnapshot.TaskEntry task,
            TaskCardMode mode) {
        int color = task.claimed() ? 0x6640362A
                : task.claimable() ? 0x804A7B36 : CARD;
        boolean hasClaim = task.claimable()
                && (mode == TaskCardMode.LIST || mode == TaskCardMode.CLAIMABLE);
        boolean hasSubmit = mode == TaskCardMode.LIST && task.unfinished()
                && "submit_item".equals(task.typeKey());
        boolean hasDetail = mode == TaskCardMode.TODO;
        boolean hasButton = hasClaim || hasSubmit || hasDetail;
        int buttonWidth = hasSubmit ? 58 : 44;
        int textRight = x + width - (hasButton ? buttonWidth + 14 : 8);

        context.fill(x, y, x + width, y + height, color);
        context.fill(x + 1, y + 1, x + width - 1, y + height - 1,
                task.claimable() ? 0x2233C9A2 : 0x1422110A);
        context.fill(x, y, x + 4, y + height, colorForTask(task));
        drawCategoryIcon(context, task.categoryKey(), x + 6, y + 6);
        drawClippedText(context, task.title(), x + 28, y + 5,
                Math.max(40, textRight - (x + 28) - 54),
                task.claimable() ? GREEN : task.claimed() ? GRAY : TEXT);
        drawRightText(context, task.status(), textRight, y + 5,
                statusColor(task));
        drawClippedText(context, task.goal(), x + 28, y + 17,
                Math.max(40, textRight - (x + 28)), MUTED);
        String progress = task.current() + "/" + task.amount();
        int rewardWidth = Math.max(40,
                textRight - (x + 28) - font.width(progress) - 8);
        drawClippedText(context, "奖励：" + formatRewardSummaryForGui(task.rewardSummary()),
                x + 28, y + 29, rewardWidth, GOLD);
        drawRightText(context, progress, textRight, y + 29, TEXT);

        addClick(x, y, width, height,
                buildTaskTooltip(task),
                () -> openDetail(task));
        if (hasClaim) {
            panelButton(context, x + width - buttonWidth - 6, y + 23,
                    buttonWidth, 16, "领取", GREEN, "领取该任务奖励",
                    () -> sendAction("claim", task.id()), ButtonStyle.PRIMARY);
        } else if (hasSubmit) {
            panelButton(context, x + width - buttonWidth - 6, y + 23,
                    buttonWidth, 16, "提交物品", GOLD, "提交背包中的目标物品",
                    () -> sendAction("submit", task.id()), ButtonStyle.PRIMARY);
        } else if (hasDetail) {
            panelButton(context, x + width - buttonWidth - 6, y + 23,
                    buttonWidth, 16, "详情", TEXT, "查看任务详情",
                    () -> openDetail(task), ButtonStyle.SECONDARY);
        }
    }

    private void drawDetail(GuiGraphicsExtractor context, int x, int y, int width) {
        if (detailTask == null) {
            drawEmpty(context, x, y + 36, "该任务已经变化，请返回任务列表刷新。");
            return;
        }
        BountyGuiSnapshot.TaskEntry task = detailTask;
        drawSectionTitle(context, "任务详情", x, y);
        drawClippedText(context, task.title(), x, y + 20,
                width - 74, task.claimable() ? GREEN : TEXT);
        drawStatusTag(context, x + width - 66, y + 18, 62, task.status(),
                statusColor(task));

        drawText(context, "目标", x, y + 42, GOLD);
        drawWrapped(context, task.goal(), x + 6, y + 55, width - 12, GREEN, 2);

        drawText(context, "进度", x, y + 78, GOLD);
        drawClippedText(context, task.current() + "/" + task.amount()
                        + "    " + periodName(task.period()) + " / "
                        + task.category() + " / " + task.typeName(),
                x + 6, y + 91, width - 12, TEXT);

        drawText(context, "奖励", x, y + 108, GOLD);
        drawWrapped(context, formatRewardSummaryForGui(task.rewardSummary())
                + "    声望：+" + task.reputation(),
                x + 6, y + 121, width - 12, GOLD, 3);

        int actionY = y + 156;
        if (task.claimable()) {
            panelButton(context, x, actionY, 82, 18, "领取奖励",
                    GREEN, "领取该任务奖励",
                    () -> sendAction("claim", task.id()), ButtonStyle.PRIMARY);
        }
        if (task.unfinished() && "submit_item".equals(task.typeKey())) {
            panelButton(context, task.claimable() ? x + 90 : x,
                    actionY, 82, 18, "提交物品",
                    GOLD, "提交背包中的目标物品",
                    () -> sendAction("submit", task.id()), ButtonStyle.PRIMARY);
        }
        panelButton(context, x + width - 72, actionY, 72, 18, "返回列表",
                TEXT, "返回上一页", () -> {
                    page = detailBackPage;
                    detailTask = null;
                }, ButtonStyle.SECONDARY);

        int techY = y + 181;
        drawClippedText(context, "taskId：" + task.id(), x, techY,
                width, GRAY);
        drawClippedText(context, "target：" + task.target()
                        + "    rewardProfile：" + snapshot.rewardProfile(),
                x, techY + 11, width, GRAY);
        drawClippedText(context, "rewardPool：" + task.rewardSource(),
                x, techY + 22, width, GRAY);
    }

    private void drawClaimable(
            GuiGraphicsExtractor context, int x, int y, int width, int contentHeight) {
        drawSectionTitle(context, "可领取奖励", x, y);
        List<BountyGuiSnapshot.TaskEntry> tasks = allTasks().stream()
                .filter(BountyGuiSnapshot.TaskEntry::claimable)
                .toList();
        if (tasks.isEmpty()) {
            drawEmpty(context, x, y + 38, "当前没有可领取奖励。");
            return;
        }
        drawScrollableTasks(context, x, y + 20, width,
                Math.max(24, contentHeight - 20),
                tasks, Page.CLAIMABLE, TaskCardMode.CLAIMABLE);
    }

    private void drawTodo(
            GuiGraphicsExtractor context, int x, int y, int width, int contentHeight) {
        drawSectionTitle(context, "未完成任务", x, y);
        List<BountyGuiSnapshot.TaskEntry> tasks = allTasks().stream()
                .filter(BountyGuiSnapshot.TaskEntry::unfinished)
                .toList();
        if (tasks.isEmpty()) {
            drawEmpty(context, x, y + 38, "没有未完成任务，可以去“可领取”看看奖励。");
            return;
        }
        drawScrollableTasks(context, x, y + 20, width,
                Math.max(24, contentHeight - 20),
                tasks, Page.TODO, TaskCardMode.TODO);
    }

    private void drawStats(GuiGraphicsExtractor context, int x, int y, int width) {
        drawSectionTitle(context, "统计", x, y);
        int gap = 8;
        int cardWidth = (width - gap * 2) / 3;
        drawStatCard(context, x, y + 20, cardWidth, "当前等级",
                snapshot.rankTitle(), GREEN);
        drawStatCard(context, x + cardWidth + gap, y + 20, cardWidth, "声望",
                String.valueOf(snapshot.reputationTotal()), GOLD);
        String next = snapshot.highestRank()
                ? "已满级"
                : snapshot.nextRankRemaining() + " 声望";
        drawStatCard(context, x + (cardWidth + gap) * 2, y + 20,
                cardWidth, "下一等级", next, TEAL);

        context.fill(x, y + 76, x + width, y + 132, CARD);
        drawText(context, "累计完成", x + 8, y + 86, GOLD);
        drawClippedText(context, "总计 " + snapshot.totalCompleted()
                        + "    每日 " + snapshot.dailyCompletedTotal()
                        + "    每周 " + snapshot.weeklyCompletedTotal()
                        + "    挑战 " + snapshot.challengeCompletedTotal(),
                x + 8, y + 101, width - 16, TEXT);
        drawClippedText(context, "最常完成分类：" + snapshot.favoriteCategory(),
                x + 8, y + 115, width - 16, MUTED);

        context.fill(x, y + 142, x + width, y + 178, CARD_DARK);
        drawClippedText(context, "当前每日：完成 "
                        + snapshot.dailyCompleted() + "/" + snapshot.dailyTotal(),
                x + 8, y + 151, width - 16, GOLD);
        drawClippedText(context, "当前每周：完成 "
                        + snapshot.weeklyCompleted() + "/" + snapshot.weeklyTotal(),
                x + 8, y + 164, width - 16, TEAL);
    }

    private void drawHistory(GuiGraphicsExtractor context, int x, int y, int width) {
        List<BountyGuiSnapshot.HistoryEntry> history = snapshot.history();
        int totalPages = Math.max(1,
                (history.size() + HISTORY_PAGE_SIZE - 1) / HISTORY_PAGE_SIZE);
        historyPage = Math.max(1, Math.min(historyPage, totalPages));
        drawSectionTitle(context, "领取历史 " + historyPage + "/" + totalPages, x, y);
        if (history.isEmpty()) {
            drawEmpty(context, x, y + 38,
                    "暂无领取历史，成功领取奖励后会显示在这里。");
            return;
        }
        int start = (historyPage - 1) * HISTORY_PAGE_SIZE;
        int end = Math.min(start + HISTORY_PAGE_SIZE, history.size());
        int rowY = y + 20;
        for (int index = start; index < end; index++) {
            BountyGuiSnapshot.HistoryEntry entry = history.get(index);
            context.fill(x, rowY, x + width, rowY + 28, CARD);
            drawClippedText(context, entry.time() + "  [" + entry.period()
                            + "][" + entry.category() + "] " + entry.title(),
                    x + 6, rowY + 4, width - 12, TEXT);
            drawClippedText(context, "+" + entry.reputation() + " 声望    "
                            + formatRewardSummaryForGui(entry.rewardSummary()),
                    x + 6, rowY + 16, width - 12, MUTED);
            rowY += 31;
        }
        int buttonY = y + 170;
        if (historyPage > 1) {
            panelButton(context, x, buttonY, 58, 18, "上一页", TEXT,
                    "查看上一页历史", () -> historyPage--, ButtonStyle.SECONDARY);
        }
        if (historyPage < totalPages) {
            panelButton(context, x + 66, buttonY, 58, 18, "下一页", TEXT,
                    "查看下一页历史", () -> historyPage++, ButtonStyle.SECONDARY);
        }
    }

    private void drawNotify(GuiGraphicsExtractor context, int x, int y, int width) {
        drawSectionTitle(context, "提醒设置", x, y);
        context.fill(x, y + 24, x + width, y + 70,
                snapshot.notifyEnabled() ? 0x704A7B36 : 0x704A1F18);
        drawText(context, "当前提醒：" + (snapshot.notifyEnabled() ? "开启" : "关闭"),
                x + 10, y + 35, snapshot.notifyEnabled() ? GREEN : RED);
        drawClippedText(context, "包含：登录摘要、可领取奖励提醒、daily / weekly 刷新提醒",
                x + 10, y + 50, width - 20, TEXT);
        panelButton(context, x, y + 88, 82, 20, "开启提醒", GREEN,
                "等同 /bounty notify on", () -> sendAction("notify_on", ""),
                ButtonStyle.PRIMARY);
        panelButton(context, x + 92, y + 88, 82, 20, "关闭提醒", RED,
                "等同 /bounty notify off", () -> sendAction("notify_off", ""),
                ButtonStyle.DANGER);
    }

    private void drawHelp(GuiGraphicsExtractor context, int x, int y, int width) {
        drawSectionTitle(context, "帮助", x, y);
        String[] lines = {
                "右键悬赏手册或输入 /bounty gui 打开本面板。",
                "每日和每周任务完成后，可在“可领取”页领取奖励。",
                "物品上交任务可在详情页点击“提交物品”。",
                "/bounty board 仍是聊天栏悬赏板后备入口。",
                "/bounty stats、/bounty history、/bounty notify 仍可直接使用。",
                "/bounty menu 可打开旧箱子式菜单作为 fallback。"
        };
        int lineY = y + 26;
        for (String line : lines) {
            drawWrapped(context, "· " + line, x, lineY, width, TEXT, 2);
            lineY += 24;
        }
    }

    private void drawBottomBar(GuiGraphicsExtractor context, int x, int y) {
        int panelWidth = panelWidth();
        int bottomY = y + panelHeight() - 25;
        int buttonX = x + NAV_WIDTH + 14;
        if (page != Page.OVERVIEW) {
            panelButton(context, buttonX, bottomY, 52, 17,
                    "返回", TEXT, "返回总览", () -> {
                        page = Page.OVERVIEW;
                        detailTask = null;
                    }, ButtonStyle.SECONDARY);
            buttonX += 58;
        }
        panelButton(context, buttonX, bottomY, 52, 17,
                "刷新", GOLD, "重新读取服务端状态",
                () -> sendAction("refresh", ""), ButtonStyle.SECONDARY);
        if (snapshot.claimable() > 0 && page != Page.OVERVIEW) {
            panelButton(context, buttonX + 58, bottomY, 68, 17,
                    "领取全部", GREEN, "领取全部可领取奖励",
                    () -> sendAction("claim_all", ""), ButtonStyle.PRIMARY);
        }
        panelButton(context, x + panelWidth - 72, bottomY, 52, 17,
                "关闭", RED, "关闭面板", () -> {
                    if (minecraft != null) {
                        minecraft.gui.setScreen(null);
                    }
                }, ButtonStyle.DANGER);
    }

    private void drawCompactRewardRow(
            GuiGraphicsExtractor context,
            int x,
            int y,
            int width,
            BountyGuiSnapshot.TaskEntry task) {
        context.fill(x, y, x + width, y + 20, 0x704A7B36);
        drawText(context, "[" + periodName(task.period()) + "][" + task.category()
                + "] " + task.title(), x + 6, y + 4, GREEN);
        drawText(context, "+" + task.reputation() + " 声望 | "
                + formatRewardSummaryForGui(task.rewardSummary()), x + 6, y + 13, MUTED);
        panelButton(context, x + width - 46, y + 2, 40, 16,
                "领取", GREEN, "领取该任务奖励",
                () -> sendAction("claim", task.id()));
        addClick(x, y, width - 52, 20, "查看详情：" + task.title(),
                () -> openDetail(task));
    }

    private void drawTodoRow(
            GuiGraphicsExtractor context,
            int x,
            int y,
            int width,
            BountyGuiSnapshot.TaskEntry task) {
        context.fill(x, y, x + width, y + 20, 0x70432B18);
        drawText(context, "[" + periodName(task.period()) + "][" + task.category()
                + "] " + task.title() + "  " + task.current()
                + "/" + task.amount(), x + 6, y + 4, TEXT);
        drawText(context, task.goal(), x + 6, y + 13, MUTED);
        panelButton(context, x + width - 46, y + 2, 40, 16,
                "详情", TEXT, "查看任务详情", () -> openDetail(task));
    }

    private void drawStatCard(
            GuiGraphicsExtractor context,
            int x,
            int y,
            int width,
            String label,
            String value,
            int color) {
        context.fill(x, y, x + width, y + 44, 0x88432B18);
        context.fill(x, y, x + width, y + 2, color);
        drawText(context, label, x + 7, y + 8, MUTED);
        drawCenteredText(context, value, x + width / 2, y + 25, color);
    }

    private void drawSectionTitle(GuiGraphicsExtractor context, String title, int x, int y) {
        drawText(context, title, x, y, GOLD);
        context.fill(x, y + 13, x + 280, y + 14, 0x66FFD36A);
    }

    private void drawStatusTag(
            GuiGraphicsExtractor context,
            int x,
            int y,
            int width,
            String text,
            int color) {
        context.fill(x, y, x + width, y + 14, 0x7A2B170D);
        context.fill(x, y + 13, x + width, y + 14, color);
        drawCenteredText(context, clippedText(text, width - 8),
                x + width / 2, y + 3, color);
    }

    private void drawEmpty(GuiGraphicsExtractor context, int x, int y, String text) {
        context.fill(x, y, x + 280, y + 46, 0x70432B18);
        drawWrapped(context, text, x + 10, y + 16, 260, MUTED, 2);
    }

    private void panelButton(
            GuiGraphicsExtractor context,
            int x,
            int y,
            int width,
            int height,
            String label,
            int color,
            String hover,
            Runnable action) {
        panelButton(context, x, y, width, height, label, color, hover, action,
                ButtonStyle.NORMAL);
    }

    private void panelButton(
            GuiGraphicsExtractor context,
            int x,
            int y,
            int width,
            int height,
            String label,
            int color,
            String hover,
            Runnable action,
            ButtonStyle style) {
        drawButtonTexture(context, x, y, width, height);
        int base = switch (style) {
            case PRIMARY -> 0x6636A172;
            case DANGER -> 0x663F1712;
            case SECONDARY -> 0x7026150B;
            case NORMAL -> 0x76342112;
        };
        int hoverBase = switch (style) {
            case PRIMARY -> 0x8845C98B;
            case DANGER -> 0x884F1D17;
            case SECONDARY -> 0x86321D10;
            case NORMAL -> 0x88422916;
        };
        context.fill(x + 1, y + 1, x + width - 1, y + height - 1,
                isMouseOver(x, y, width, height) ? hoverBase : base);
        context.fill(x + 2, y + 2, x + width - 2, y + 3,
                style == ButtonStyle.PRIMARY ? 0xAAFFD36A : 0x553F2712);
        if (style == ButtonStyle.PRIMARY) {
            context.fill(x + 2, y + 3, x + 4, y + height - 2, color);
        }
        drawCenteredText(context, label, x + width / 2, y + (height - 8) / 2,
                color);
        addClick(x, y, width, height, hover, action);
    }

    private void smallButton(
            GuiGraphicsExtractor context,
            int x,
            int y,
            int width,
            int height,
            String label,
            int color,
            String hover,
            Runnable action) {
        context.fill(x, y, x + width, y + height, 0xAA4A1F18);
        context.fill(x + 1, y + 1, x + width - 1, y + height - 1,
                isMouseOver(x, y, width, height) ? 0xAA7E3428 : 0x884A1F18);
        drawCenteredText(context, label, x + width / 2, y + 5, color);
        addClick(x, y, width, height, hover, action);
    }

    private void drawCategoryIcon(
            GuiGraphicsExtractor context, String categoryKey, int x, int y) {
        int index = switch (categoryKey) {
            case "combat" -> 0;
            case "mining" -> 1;
            case "farming" -> 2;
            case "fishing" -> 3;
            case "exploration" -> 4;
            case "submit" -> 5;
            case "trade" -> 6;
            case "challenge" -> 7;
            default -> 8;
        };
        drawTexture(context, ICONS_TEXTURE, x, y,
                index * 16, 0, 16, 16, 160, 16);
    }

    private void drawButtonTexture(
            GuiGraphicsExtractor context, int x, int y, int width, int height) {
        int corner = 5;
        drawTexture(context, BUTTON_TEXTURE, x, y,
                0, 0, corner, corner, 64, 20);
        drawTexture(context, BUTTON_TEXTURE, x + width - corner, y,
                64 - corner, 0, corner, corner, 64, 20);
        drawTexture(context, BUTTON_TEXTURE, x, y + height - corner,
                0, 20 - corner, corner, corner, 64, 20);
        drawTexture(context, BUTTON_TEXTURE,
                x + width - corner, y + height - corner,
                64 - corner, 20 - corner, corner, corner, 64, 20);
        tileTexture(context, BUTTON_TEXTURE,
                x + corner, y, width - corner * 2, corner,
                corner, 0, 16, corner, 64, 20);
        tileTexture(context, BUTTON_TEXTURE,
                x + corner, y + height - corner, width - corner * 2, corner,
                corner, 20 - corner, 16, corner, 64, 20);
        tileTexture(context, BUTTON_TEXTURE,
                x, y + corner, corner, height - corner * 2,
                0, corner, corner, 10, 64, 20);
        tileTexture(context, BUTTON_TEXTURE,
                x + width - corner, y + corner, corner, height - corner * 2,
                64 - corner, corner, corner, 10, 64, 20);
        tileTexture(context, BUTTON_TEXTURE,
                x + corner, y + corner,
                width - corner * 2, height - corner * 2,
                20, 6, 16, 8, 64, 20);
    }

    private void tileTexture(
            GuiGraphicsExtractor context,
            Identifier texture,
            int x,
            int y,
            int width,
            int height,
            int sourceX,
            int sourceY,
            int tileWidth,
            int tileHeight,
            int textureWidth,
            int textureHeight) {
        if (width <= 0 || height <= 0) {
            return;
        }
        for (int offsetY = 0; offsetY < height; offsetY += tileHeight) {
            int drawHeight = Math.min(tileHeight, height - offsetY);
            for (int offsetX = 0; offsetX < width; offsetX += tileWidth) {
                int drawWidth = Math.min(tileWidth, width - offsetX);
                drawTexture(context, texture,
                        x + offsetX, y + offsetY,
                        sourceX, sourceY,
                        drawWidth, drawHeight,
                        textureWidth, textureHeight);
            }
        }
    }

    private void drawTexture(
            GuiGraphicsExtractor context,
            Identifier texture,
            int x,
            int y,
            int sourceX,
            int sourceY,
            int width,
            int height,
            int textureWidth,
            int textureHeight) {
        context.blit(RenderPipelines.GUI_TEXTURED, texture,
                x, y, sourceX, sourceY, width, height,
                textureWidth, textureHeight);
    }

    private void drawScrollableTasks(
            GuiGraphicsExtractor context,
            int x,
            int y,
            int width,
            int viewportHeight,
            List<BountyGuiSnapshot.TaskEntry> tasks,
            Page scrollPage,
            TaskCardMode mode) {
        int contentHeight = taskListContentHeight(tasks);
        int maxScroll = maxScrollOffset(contentHeight, viewportHeight);
        int scrollOffset = clampScrollOffset(scrollPage, maxScroll);
        boolean hasScrollbar = maxScroll > 0;
        int listWidth = width - (hasScrollbar ? 7 : 0);
        int listBottom = y + viewportHeight;

        int oldClipLeft = clickClipLeft;
        int oldClipTop = clickClipTop;
        int oldClipRight = clickClipRight;
        int oldClipBottom = clickClipBottom;
        clickClipLeft = x;
        clickClipTop = y;
        clickClipRight = x + listWidth;
        clickClipBottom = listBottom;

        context.enableScissor(x, y, x + listWidth, listBottom);
        try {
            for (int index = 0; index < tasks.size(); index++) {
                int cardY = y + index * TASK_CARD_STEP - scrollOffset;
                if (cardY + TASK_CARD_HEIGHT < y) {
                    continue;
                }
                if (cardY > listBottom) {
                    break;
                }
                drawTaskCard(context, x, cardY, listWidth, TASK_CARD_HEIGHT,
                        tasks.get(index), mode);
            }
        } finally {
            context.disableScissor();
            clickClipLeft = oldClipLeft;
            clickClipTop = oldClipTop;
            clickClipRight = oldClipRight;
            clickClipBottom = oldClipBottom;
        }

        if (hasScrollbar) {
            drawScrollbar(context, x + width - 4, y, viewportHeight,
                    scrollOffset, maxScroll, contentHeight);
        }
    }

    private void drawScrollbar(
            GuiGraphicsExtractor context,
            int x,
            int y,
            int viewportHeight,
            int scrollOffset,
            int maxScroll,
            int contentHeight) {
        context.fill(x, y, x + 3, y + viewportHeight, 0x5522110A);
        int thumbHeight = Math.max(16,
                viewportHeight * viewportHeight / Math.max(1, contentHeight));
        thumbHeight = Math.min(viewportHeight, thumbHeight);
        int travel = Math.max(0, viewportHeight - thumbHeight);
        int thumbY = y;
        if (maxScroll > 0 && travel > 0) {
            thumbY += scrollOffset * travel / maxScroll;
        }
        context.fill(x, thumbY, x + 3, thumbY + thumbHeight, 0xAAFFD36A);
    }

    private void drawHover(GuiGraphicsExtractor context, int mouseX, int mouseY) {
        for (ClickArea area : clickAreas) {
            if (area.contains(mouseX, mouseY) && !area.hover().isBlank()) {
                context.setTooltipForNextFrame(font, Component.literal(area.hover()),
                        mouseX, mouseY);
                return;
            }
        }
    }

    private void drawText(
            GuiGraphicsExtractor context, String text, int x, int y, int color) {
        context.text(font, text, x, y, color, false);
    }

    private void drawClippedText(
            GuiGraphicsExtractor context,
            String text,
            int x,
            int y,
            int maxWidth,
            int color) {
        context.text(font, clippedText(text, maxWidth),
                x, y, color, false);
    }

    private void drawRightText(
            GuiGraphicsExtractor context, String text, int rightX, int y, int color) {
        context.text(font, text,
                rightX - font.width(text), y, color, false);
    }

    private void drawCenteredText(
            GuiGraphicsExtractor context, String text, int centerX, int y, int color) {
        context.text(font, text,
                centerX - font.width(text) / 2, y, color, false);
    }

    private String clippedText(String text, int maxWidth) {
        String safe = text == null ? "" : text;
        if (maxWidth <= 0 || safe.isEmpty()) {
            return "";
        }
        if (font.width(safe) <= maxWidth) {
            return safe;
        }
        String suffix = "…";
        int suffixWidth = font.width(suffix);
        if (suffixWidth > maxWidth) {
            return "";
        }
        int end = safe.length();
        while (end > 0
                && font.width(safe.substring(0, end)) + suffixWidth
                > maxWidth) {
            end--;
        }
        return safe.substring(0, end) + suffix;
    }

    private String buildTaskTooltip(BountyGuiSnapshot.TaskEntry task) {
        return task.title()
                + "\n目标：" + task.goal()
                + "\n奖励：" + formatRewardSummaryForGui(task.rewardSummary())
                + "\n状态：" + task.status()
                + "\n进度：" + task.current() + "/" + task.amount()
                + "\ntaskId：" + task.id();
    }

    private String formatRewardSummaryForGui(String rewardSummary) {
        if (rewardSummary == null || rewardSummary.isBlank()) {
            return "无奖励";
        }
        String[] rawParts = rewardSummary.split("\\s*[，,]\\s*");
        List<String> parts = new ArrayList<>();
        for (String rawPart : rawParts) {
            String part = formatRewardPartForGui(rawPart);
            if (!part.isBlank()) {
                parts.add(part);
            }
        }
        return parts.isEmpty() ? "无奖励" : String.join("，", parts);
    }

    private String formatRewardPartForGui(String rawPart) {
        String part = rawPart == null ? "" : rawPart.trim();
        if (part.isEmpty()) {
            return "";
        }

        Matcher xpMatcher = XP_REWARD_PATTERN.matcher(part);
        if (xpMatcher.matches()) {
            return "XP " + xpMatcher.group(1);
        }

        Matcher itemMatcher = ITEM_REWARD_PATTERN.matcher(part);
        if (itemMatcher.matches()) {
            return formatItemNameForGui(itemMatcher.group(1))
                    + "×" + itemMatcher.group(2);
        }

        return formatItemNameForGui(part);
    }

    private String formatItemNameForGui(String rawItemId) {
        String itemId = rawItemId == null ? "" : rawItemId.trim();
        if (itemId.isEmpty()) {
            return "";
        }

        String key = itemId.toLowerCase(Locale.ROOT);
        String mapped = ITEM_NAMES.get(key);
        if (mapped != null) {
            return mapped;
        }

        String shortName = itemId;
        if (shortName.startsWith("#")) {
            shortName = shortName.substring(1);
        }
        int namespace = shortName.indexOf(':');
        if (namespace >= 0 && namespace + 1 < shortName.length()) {
            shortName = shortName.substring(namespace + 1);
        }
        return shortName.replace('_', ' ');
    }

    private void drawWrapped(
            GuiGraphicsExtractor context,
            String text,
            int x,
            int y,
            int width,
            int color,
            int maxLines) {
        List<FormattedCharSequence> lines =
                font.split(Component.literal(text), width);
        for (int index = 0;
             index < lines.size() && index < maxLines;
             index++) {
            context.text(font, lines.get(index),
                    x, y + index * 10, color, false);
        }
    }

    private void openDetail(BountyGuiSnapshot.TaskEntry task) {
        detailTask = task;
        detailBackPage = switch (task.period()) {
            case "weekly" -> Page.WEEKLY;
            case "daily" -> Page.DAILY;
            default -> page;
        };
        page = Page.DETAIL;
    }

    private void sendAction(String action, String taskId) {
        if (ClientPlayNetworking.canSend(BountyGuiNetworking.GuiActionPayload.ID)) {
            ClientPlayNetworking.send(
                    new BountyGuiNetworking.GuiActionPayload(action, taskId));
        }
    }

    private List<BountyGuiSnapshot.TaskEntry> allTasks() {
        List<BountyGuiSnapshot.TaskEntry> tasks = new ArrayList<>();
        tasks.addAll(snapshot.dailyTasks());
        tasks.addAll(snapshot.weeklyTasks());
        tasks.sort(Comparator
                .comparing((BountyGuiSnapshot.TaskEntry task) ->
                        "weekly".equals(task.period()) ? 1 : 0)
                .thenComparing(BountyGuiSnapshot.TaskEntry::id));
        return tasks;
    }

    private List<BountyGuiSnapshot.TaskEntry> tasksForPage(Page page) {
        return switch (page) {
            case DAILY -> snapshot.dailyTasks();
            case WEEKLY -> snapshot.weeklyTasks();
            case CLAIMABLE -> allTasks().stream()
                    .filter(BountyGuiSnapshot.TaskEntry::claimable)
                    .toList();
            case TODO -> allTasks().stream()
                    .filter(BountyGuiSnapshot.TaskEntry::unfinished)
                    .toList();
            default -> List.of();
        };
    }

    private boolean isScrollableTaskPage(Page page) {
        return page == Page.DAILY || page == Page.WEEKLY
                || page == Page.CLAIMABLE || page == Page.TODO;
    }

    private int taskListContentHeight(List<BountyGuiSnapshot.TaskEntry> tasks) {
        if (tasks.isEmpty()) {
            return 0;
        }
        return (tasks.size() - 1) * TASK_CARD_STEP + TASK_CARD_HEIGHT;
    }

    private int maxScrollOffset(int contentHeight, int viewportHeight) {
        return Math.max(0, contentHeight - viewportHeight);
    }

    private int clampScrollOffset(Page page, int maxScroll) {
        int scrollOffset = Math.max(0, Math.min(maxScroll, getScrollOffset(page)));
        setScrollOffset(page, scrollOffset);
        return scrollOffset;
    }

    private void clampAllScrollOffsets() {
        int viewportHeight = taskViewportHeight();
        dailyScrollOffset = Math.max(0, Math.min(dailyScrollOffset,
                maxScrollOffset(taskListContentHeight(snapshot.dailyTasks()),
                        viewportHeight)));
        weeklyScrollOffset = Math.max(0, Math.min(weeklyScrollOffset,
                maxScrollOffset(taskListContentHeight(snapshot.weeklyTasks()),
                        viewportHeight)));
        claimableScrollOffset = Math.max(0, Math.min(claimableScrollOffset,
                maxScrollOffset(taskListContentHeight(tasksForPage(Page.CLAIMABLE)),
                        viewportHeight)));
        todoScrollOffset = Math.max(0, Math.min(todoScrollOffset,
                maxScrollOffset(taskListContentHeight(tasksForPage(Page.TODO)),
                        viewportHeight)));
    }

    private int getScrollOffset(Page page) {
        return switch (page) {
            case DAILY -> dailyScrollOffset;
            case WEEKLY -> weeklyScrollOffset;
            case CLAIMABLE -> claimableScrollOffset;
            case TODO -> todoScrollOffset;
            default -> 0;
        };
    }

    private void setScrollOffset(Page page, int scrollOffset) {
        switch (page) {
            case DAILY -> dailyScrollOffset = scrollOffset;
            case WEEKLY -> weeklyScrollOffset = scrollOffset;
            case CLAIMABLE -> claimableScrollOffset = scrollOffset;
            case TODO -> todoScrollOffset = scrollOffset;
            default -> {
            }
        }
    }

    private boolean isMouseOverTaskViewport(double mouseX, double mouseY) {
        int contentX = left() + NAV_WIDTH + 14;
        int contentY = top() + HEADER_HEIGHT + 10;
        int contentW = Math.max(80, panelWidth() - NAV_WIDTH - 28);
        int listTop = contentY + 20;
        int listBottom = listTop + taskViewportHeight();
        return mouseX >= contentX && mouseX < contentX + contentW
                && mouseY >= listTop && mouseY < listBottom;
    }

    private int taskViewportHeight() {
        int contentH = Math.max(40,
                panelHeight() - HEADER_HEIGHT - BOTTOM_HEIGHT - 18);
        return Math.max(24, contentH - 20);
    }

    private int unfinishedTasks() {
        int count = 0;
        for (BountyGuiSnapshot.TaskEntry task : snapshot.dailyTasks()) {
            if (task.unfinished()) {
                count++;
            }
        }
        for (BountyGuiSnapshot.TaskEntry task : snapshot.weeklyTasks()) {
            if (task.unfinished()) {
                count++;
            }
        }
        return count;
    }

    private int left() {
        return (width - panelWidth()) / 2;
    }

    private int top() {
        return (height - panelHeight()) / 2;
    }

    private int panelWidth() {
        return Math.min(PANEL_WIDTH, Math.max(220, width - 8));
    }

    private int panelHeight() {
        return Math.min(PANEL_HEIGHT, Math.max(150, height - 8));
    }

    private void addClick(
            int x, int y, int width, int height, String hover, Runnable action) {
        int clippedX = Math.max(x, clickClipLeft);
        int clippedY = Math.max(y, clickClipTop);
        int clippedRight = Math.min(x + width, clickClipRight);
        int clippedBottom = Math.min(y + height, clickClipBottom);
        if (clippedRight <= clippedX || clippedBottom <= clippedY) {
            return;
        }
        clickAreas.add(new ClickArea(clippedX, clippedY,
                clippedRight - clippedX, clippedBottom - clippedY,
                hover, action));
    }

    private boolean isMouseOver(int x, int y, int width, int height) {
        double mouseX = minecraft == null ? -1 : minecraft.mouseHandler.xpos()
                * this.width / minecraft.getWindow().getScreenWidth();
        double mouseY = minecraft == null ? -1 : minecraft.mouseHandler.ypos()
                * this.height / minecraft.getWindow().getScreenHeight();
        return mouseX >= x && mouseX < x + width
                && mouseY >= y && mouseY < y + height;
    }

    private static int colorForTask(BountyGuiSnapshot.TaskEntry task) {
        return switch (task.categoryKey()) {
            case "combat" -> 0xFFB8534C;
            case "mining" -> 0xFF92A6AA;
            case "farming" -> 0xFF75B85A;
            case "fishing" -> 0xFF4DA0D8;
            case "exploration" -> 0xFF54D6B1;
            case "submit" -> 0xFFE5B75D;
            case "trade" -> 0xFF49C782;
            case "challenge" -> 0xFFD86666;
            case "long_term" -> 0xFFB986D6;
            default -> 0xFFB8A27A;
        };
    }

    private static int statusColor(BountyGuiSnapshot.TaskEntry task) {
        if (task.claimed()) {
            return GRAY;
        }
        if (task.claimable()) {
            return GREEN;
        }
        return GOLD;
    }

    private static String periodName(String period) {
        return switch (period) {
            case "daily" -> "每日";
            case "weekly" -> "每周";
            default -> "未知";
        };
    }

    private enum Page {
        OVERVIEW("总览"),
        DAILY("每日任务"),
        WEEKLY("每周任务"),
        DETAIL("任务详情"),
        CLAIMABLE("可领取"),
        TODO("未完成"),
        STATS("统计"),
        HISTORY("历史"),
        NOTIFY("提醒"),
        HELP("帮助");

        private final String label;

        Page(String label) {
            this.label = label;
        }

        private String label() {
            return label;
        }
    }

    private enum TaskCardMode {
        LIST,
        CLAIMABLE,
        TODO
    }

    private enum ButtonStyle {
        PRIMARY,
        NORMAL,
        SECONDARY,
        DANGER
    }

    private record ClickArea(
            int x, int y, int width, int height, String hover, Runnable action) {
        private boolean contains(double mouseX, double mouseY) {
            return mouseX >= x && mouseX < x + width
                    && mouseY >= y && mouseY < y + height;
        }
    }
}
