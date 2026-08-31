package com.example.dailybounty.client.gui;

import com.example.dailybounty.editor.BountyEditorSnapshot;
import com.example.dailybounty.network.BountyEditorNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Separate admin-only editor screen for schema v3 task pools.
 */
public final class BountyEditorScreen extends Screen {
    private static final int MAX_PANEL_WIDTH = 470;
    private static final int MAX_PANEL_HEIGHT = 300;
    private static final int MIN_PANEL_WIDTH = 220;
    private static final int MIN_PANEL_HEIGHT = 170;
    private static final int MARGIN = 12;
    private static final int TOP_BAR_HEIGHT = 36;
    private static final int BOTTOM_BAR_HEIGHT = 46;
    private static final int CONTENT_GAP = 8;
    private static final int BUTTON_GAP = 8;
    private static final int BUTTON_HEIGHT = 18;
    private static final int TEXT = 0xFFE9D8B3;
    private static final int MUTED = 0xFFB8A27A;
    private static final int GOLD = 0xFFFFD36A;
    private static final int GREEN = 0xFF65D889;
    private static final int RED = 0xFFFF6B5D;
    private static final int TEAL = 0xFF54D6B1;
    private static final int CARD = 0x88432B18;
    private static final int ROW_HEIGHT = 38;
    private static final int SCROLL_STEP = 28;
    private static final int FIELD_HEIGHT = 18;
    private static final int FIELD_INPUT_OFFSET = 11;
    private static final int FORM_BOTTOM_PADDING = 40;
    private static final int SELECT_BUTTON_WIDTH = 46;
    private static final int SELECT_BUTTON_GAP = 4;
    private static final int SELECTOR_ROW_HEIGHT = 30;
    private static final int REWARD_POOL_ROW_HEIGHT = 40;
    private static final int POOL_ROW_HEIGHT = 48;
    private static final int REWARD_ROW_HEIGHT = 28;
    private static final int ITEM_ROW_HEIGHT = 24;
    private static final int TARGET_ROW_HEIGHT = 30;
    private static final Set<String> STABLE_CROP_TARGETS = Set.of(
            "minecraft:wheat",
            "minecraft:carrots",
            "minecraft:potatoes",
            "minecraft:beetroots",
            "minecraft:pumpkin",
            "minecraft:melon",
            "minecraft:sugar_cane",
            "minecraft:bamboo");

    private BountyEditorSnapshot snapshot;
    private String statusMessage;
    private Page page = Page.HOME;
    private Period period = Period.DAILY;
    private int selectedIndex = -1;
    private boolean creatingTask;
    private int dailyScrollOffset;
    private int weeklyScrollOffset;
    private int formScrollOffset;
    private int formContentHeight = 1;
    private int selectorScrollOffset;
    private int rewardPoolScrollOffset;
    private int rewardEditScrollOffset;
    private int itemSelectorScrollOffset;
    private BountyEditorSnapshot.TaskEntry pendingDelete;
    private int pendingDeleteIndex = -1;
    private Period pendingDeletePeriod = Period.DAILY;
    private Period pendingClearPeriod = Period.DAILY;
    private int pendingClearCount;
    private EditBox focusedField;
    private final List<BountyEditorSnapshot.TaskEntry> dailyTasks = new ArrayList<>();
    private final List<BountyEditorSnapshot.TaskEntry> weeklyTasks = new ArrayList<>();
    private final List<BountyEditorSnapshot.RewardPoolEntry> rootRewardPools = new ArrayList<>();
    private final List<BountyEditorSnapshot.RewardPoolEntry> profileRewardPools = new ArrayList<>();
    private final List<BountyEditorSnapshot.RewardEntry> editingRewards = new ArrayList<>();
    private final List<ClickArea> clickAreas = new ArrayList<>();
    private final List<EditField> editFields = new ArrayList<>();
    private EditBox idField;
    private EditBox titleField;
    private EditBox descriptionField;
    private EditBox typeField;
    private EditBox categoryField;
    private EditBox targetField;
    private EditBox amountField;
    private EditBox rewardPoolField;
    private EditBox reputationField;
    private EditBox poolIdField;
    private EditBox rewardItemField;
    private EditBox rewardAmountField;
    private EditBox xpAmountField;
    private EditBox itemSearchField;
    private EditBox targetSearchField;
    private int editingRewardPoolIndex = -1;
    private int pendingDeleteRewardPoolIndex = -1;
    private PoolSource editingRewardPoolSource = PoolSource.ROOT;
    private PoolSource newRewardPoolSource = PoolSource.ROOT;
    private PoolSource pendingDeleteRewardPoolSource = PoolSource.ROOT;
    private BulkDeleteAction pendingBulkDeleteAction = BulkDeleteAction.DELETE_UNUSED;
    private int editingXpRewardIndex = -1;
    private boolean creatingRewardPool;
    private TargetSelectorMode targetSelectorMode = TargetSelectorMode.ENTITY;
    private boolean cropSelectorAllBlocks;

    public BountyEditorScreen(BountyEditorSnapshot snapshot, String message) {
        super(Component.translatable("screen.daily_bounty.editor.title"));
        replaceSnapshot(snapshot, message);
    }

    public void updateData(BountyEditorSnapshot snapshot, String message) {
        replaceSnapshot(snapshot, message);
        if (page == Page.EDIT || isSelectorPage(page) || page == Page.REWARD_POOL_EDIT
                || page == Page.ITEM_SELECT || page == Page.TARGET_SELECT) {
            page = Page.HOME;
            clearEditFields();
            clearRewardPoolEdit();
        }
    }

    private void replaceSnapshot(BountyEditorSnapshot snapshot, String message) {
        this.snapshot = snapshot;
        this.statusMessage = message == null ? "" : message;
        dailyTasks.clear();
        dailyTasks.addAll(snapshot.dailyTasks());
        weeklyTasks.clear();
        weeklyTasks.addAll(snapshot.weeklyTasks());
        rootRewardPools.clear();
        rootRewardPools.addAll(snapshot.rootRewardPoolEntries());
        profileRewardPools.clear();
        profileRewardPools.addAll(snapshot.profileRewardPoolEntries());
        clampScrollOffsets();
    }

    @Override
    protected void init() {
        if (page == Page.EDIT && editFields.isEmpty()) {
            setupEditFields(currentEditTask());
        }
        if (page == Page.REWARD_POOL_EDIT && poolIdField == null) {
            setupRewardPoolFields(currentEditableRewardPool());
        }
        updateEditFieldLayout();
        updateRewardPoolFieldLayout();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) {
        context.fill(0, 0, width, height, 0xA0000000);
        clickAreas.clear();

        int panelLeft = panelLeft();
        int panelTop = panelTop();
        int panelWidth = panelWidth();
        int panelHeight = panelHeight();
        context.fill(panelLeft, panelTop, panelLeft + panelWidth,
                panelTop + panelHeight, 0xF01E1008);
        context.fill(panelLeft + 1, panelTop + 1, panelLeft + panelWidth - 1,
                panelTop + panelHeight - 1, 0xAA2B170D);

        drawTopBar(context, panelLeft, panelTop, panelWidth);
        switch (page) {
            case HOME -> drawHome(context);
            case LIST -> drawList(context);
            case EDIT -> drawEdit(context, mouseX, mouseY, delta);
            case DELETE -> drawDeleteConfirm(context);
            case CLEAR_POOL -> drawClearPoolConfirm(context);
            case TYPE_SELECT -> drawTypeSelector(context);
            case CATEGORY_SELECT -> drawCategorySelector(context);
            case REWARD_POOL_SELECT -> drawRewardPoolSelector(context);
            case REWARD_POOL_MANAGE -> drawRewardPoolManage(context);
            case REWARD_POOL_EDIT -> drawRewardPoolEdit(context, mouseX, mouseY, delta);
            case REWARD_POOL_DELETE -> drawRewardPoolDeleteConfirm(context);
            case REWARD_POOL_BULK_DELETE -> drawBulkDeleteConfirm(context);
            case ITEM_SELECT -> drawItemSelector(context, mouseX, mouseY, delta);
            case TARGET_SELECT -> drawTargetSelector(context, mouseX, mouseY, delta);
        }
        drawHover(context, mouseX, mouseY);
    }

    private void drawTopBar(GuiGraphicsExtractor context, int x, int y, int panelWidth) {
        drawClippedText(context, tr("screen.daily_bounty.editor.title"),
                x + 14, y + 10, panelWidth - 84, GOLD);
        button(context, x + panelWidth - 58, y + 8, 42, 17,
                tr("screen.daily_bounty.editor.close"), RED, () -> {
                    if (minecraft != null) {
                        minecraft.gui.setScreen(null);
                    }
                });
        context.fill(x + 8, y + TOP_BAR_HEIGHT - 2,
                x + panelWidth - 8, y + TOP_BAR_HEIGHT - 1, 0x66FFD36A);
    }

    private void drawHome(GuiGraphicsExtractor context) {
        int x = contentLeft();
        int y = contentTop();
        int w = contentWidth();
        drawText(context, tr("screen.daily_bounty.editor.config_file"), x, y, GOLD);
        drawClippedText(context, snapshot.configPath(), x, y + 13, w, MUTED);
        drawClippedText(context, tr("screen.daily_bounty.editor.schema_version")
                + "：" + snapshot.schemaVersion()
                + "    " + tr("screen.daily_bounty.editor.mode")
                + "：" + snapshot.mode(), x, y + 32, w, TEXT);
        drawClippedText(context, tr("screen.daily_bounty.editor.reward_profile")
                        + "：" + snapshot.rewardProfile(),
                x, y + 45, w, TEXT);
        drawClippedText(context, tr("screen.daily_bounty.editor.daily_pool")
                + "：" + dailyTasks.size()
                + "    " + tr("screen.daily_bounty.editor.weekly_pool")
                + "：" + weeklyTasks.size()
                + "    " + tr("screen.daily_bounty.editor.warnings")
                + "：" + snapshot.warnings().size(),
                x, y + 58, w, snapshot.warnings().isEmpty() ? GREEN : GOLD);

        int boxY = y + 78;
        if (!snapshot.editable()) {
            context.fill(x, boxY, x + w, boxY + 36, 0x884A1F18);
            drawWrapped(context,
                    tr("screen.daily_bounty.editor.schema_v3_required"),
                    x + 8, boxY + 8, w - 16, RED, 2);
        } else if (!snapshot.warnings().isEmpty()) {
            context.fill(x, boxY, x + w, boxY + 36, CARD);
            drawClippedText(context, snapshot.warnings().get(0),
                    x + 8, boxY + 13, w - 16, GOLD);
        }
        if (!statusMessage.isBlank()) {
            drawWrapped(context, statusMessage, x, y + 122, w,
                    statusMessage.startsWith("保存失败") ? RED : GREEN, 2);
        }

        int buttonY = bottomButtonY();
        int gap = 5;
        int slot = Math.max(34, (w - gap * 4) / 5);
        button(context, x, buttonY, slot, 18,
                tr("screen.daily_bounty.editor.edit_daily"), GOLD,
                () -> openList(Period.DAILY));
        button(context, x + (slot + gap), buttonY, slot, 18,
                tr("screen.daily_bounty.editor.edit_weekly"), TEAL,
                () -> openList(Period.WEEKLY));
        button(context, x + (slot + gap) * 2, buttonY, slot, 18,
                tr("screen.daily_bounty.editor.reward_pool_manage"), GOLD,
                this::openRewardPoolManage);
        button(context, x + (slot + gap) * 3, buttonY, slot, 18,
                tr("screen.daily_bounty.editor.save_config"), GREEN, this::sendSave);
        button(context, x + (slot + gap) * 4, buttonY,
                Math.max(30, w - (slot + gap) * 4), 18,
                tr("screen.daily_bounty.editor.refresh"), TEXT, this::sendRefresh);
    }

    private void drawList(GuiGraphicsExtractor context) {
        List<BountyEditorSnapshot.TaskEntry> tasks = tasksFor(period);
        int x = contentLeft();
        int y = contentTop();
        int w = contentWidth();
        int backWidth = 42;
        boolean compactButtons = w < 188;
        int clearWidth = compactButtons ? 42 : 72;
        int newWidth = compactButtons ? 42 : 62;
        int gap = 6;
        int buttonTotal = newWidth + clearWidth + backWidth + gap * 2;
        int newX;
        int clearX;
        int backX;
        int titleWidth;
        if (buttonTotal > w) {
            int slot = Math.max(24, (w - gap * 2) / 3);
            newWidth = slot;
            clearWidth = slot;
            backWidth = Math.max(24, w - slot * 2 - gap * 2);
            newX = x;
            clearX = newX + newWidth + gap;
            backX = clearX + clearWidth + gap;
            titleWidth = 0;
        } else {
            backX = x + w - backWidth;
            clearX = backX - gap - clearWidth;
            newX = clearX - gap - newWidth;
            titleWidth = Math.max(20, newX - x - gap);
        }
        if (titleWidth > 0) {
            drawClippedText(context, periodName(period), x, y, titleWidth, GOLD);
        }
        button(context, newX, y - 3, newWidth, 17,
                compactButtons ? tr("screen.daily_bounty.editor.new")
                        : tr("screen.daily_bounty.editor.new_task"), GREEN,
                this::openNewTask);
        button(context, clearX, y - 3, clearWidth, 17,
                compactButtons ? tr("screen.daily_bounty.editor.clear")
                        : tr("screen.daily_bounty.editor.clear_pool"), RED,
                this::openClearPoolConfirm);
        button(context, backX, y - 3, backWidth, 17,
                tr("screen.daily_bounty.editor.back"), TEXT,
                () -> page = Page.HOME);

        int listTop = y + 22;
        int listHeight = viewportHeightFrom(listTop);
        int maxScroll = Math.max(0, tasks.size() * ROW_HEIGHT - listHeight);
        setScroll(period, Math.max(0, Math.min(getScroll(period), maxScroll)));
        int scroll = getScroll(period);
        int listWidth = w - (maxScroll > 0 ? 7 : 0);
        context.enableScissor(x, listTop, x + listWidth, listTop + listHeight);
        try {
            for (int index = 0; index < tasks.size(); index++) {
                int rowY = listTop + index * ROW_HEIGHT - scroll;
                if (rowY + ROW_HEIGHT < listTop) {
                    continue;
                }
                if (rowY > listTop + listHeight) {
                    break;
                }
                drawTaskRow(context, tasks.get(index), index, x, rowY, listWidth - 4);
            }
        } finally {
            context.disableScissor();
        }
        if (maxScroll > 0) {
            drawScrollbar(context, x + w - 3, listTop, listHeight, scroll, maxScroll,
                    tasks.size() * ROW_HEIGHT);
        }
        if (tasks.isEmpty() && listHeight > 0) {
            drawWrapped(context, tr("screen.daily_bounty.editor.empty_pool"),
                    x, listTop + 8, w, MUTED, 2);
        }
    }

    private void drawTaskRow(
            GuiGraphicsExtractor context,
            BountyEditorSnapshot.TaskEntry task,
            int index,
            int x,
            int y,
            int rowWidth) {
        context.fill(x, y, x + rowWidth, y + ROW_HEIGHT - 3, CARD);
        int buttonSpace = Math.min(92, rowWidth / 3);
        drawClippedText(context, task.id() + "  " + task.title(),
                x + 6, y + 5, rowWidth - buttonSpace - 10, TEXT);
        drawClippedText(context, displayTaskType(task.type()) + " / "
                        + displayCategory(task.category())
                        + " / " + task.target(),
                x + 6, y + 18, rowWidth - buttonSpace - 10, MUTED);
        drawRightText(context, "x" + task.amount(), x + rowWidth - buttonSpace - 8,
                y + 5, GOLD);
        button(context, x + rowWidth - 84, y + 8, 38, 17,
                tr("screen.daily_bounty.editor.edit"), GREEN,
                () -> openEditTask(index, false));
        button(context, x + rowWidth - 42, y + 8, 38, 17,
                tr("screen.daily_bounty.editor.delete"), RED,
                () -> openDelete(index));
    }

    private void drawEdit(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) {
        ensureEditFields();
        updateEditFieldLayout();
        int x = contentLeft();
        int y = contentTop();
        int w = contentWidth();
        int viewportTop = editViewportTop();
        int viewportBottom = editViewportBottom();
        int viewportHeight = Math.max(1, viewportBottom - viewportTop);
        int maxScroll = Math.max(0, formContentHeight - viewportHeight);
        formScrollOffset = Math.max(0, Math.min(formScrollOffset, maxScroll));
        updateEditFieldLayout();

        drawText(context, creatingTask
                ? tr("screen.daily_bounty.editor.new_task")
                : tr("screen.daily_bounty.editor.edit_task"), x, y, GOLD);
        drawClippedText(context, tr("screen.daily_bounty.editor.direct_rewards")
                        + "："
                        + (currentDirectRewards().isEmpty()
                        ? tr("screen.daily_bounty.editor.none")
                        : tr("screen.daily_bounty.editor.read_only_keep")),
                x + 100, y, w - 100, currentDirectRewards().isEmpty() ? MUTED : GOLD);
        drawClippedText(context, targetHint(),
                x, y + 12, w, targetWarning().isBlank() ? MUTED : GOLD);
        if (!targetWarning().isBlank()) {
            drawClippedText(context, targetWarning(), x, y + 24, w, RED);
        }
        if (rewardPoolField != null && !rewardPoolExists(rewardPoolField.getValue())) {
            drawClippedText(context,
                    tr("screen.daily_bounty.editor.reward_pool_missing"),
                    x + 100, y + 24, w - 100, RED);
        }

        context.enableScissor(x, viewportTop, x + w, viewportBottom);
        try {
            drawEditFieldLabels(context);
            for (EditField editField : editFields) {
                EditBox field = editField.field();
                if (isFieldVisible(field, viewportTop, viewportBottom)) {
                    field.extractWidgetRenderState(context, mouseX, mouseY, delta);
                }
            }
            drawEditSelectorButtons(context, viewportTop, viewportBottom);
        } finally {
            context.disableScissor();
        }
        if (maxScroll > 0) {
            drawScrollbar(context, x + w - 3, viewportTop, viewportHeight,
                    formScrollOffset, maxScroll, formContentHeight);
        }
        drawEditBottomBar(context);
    }

    private void drawEditBottomBar(GuiGraphicsExtractor context) {
        ButtonSpec save = new ButtonSpec(
                tr("screen.daily_bounty.editor.save_temporary"),
                112, GREEN, this::saveEditToDraft);
        ButtonSpec cancel = new ButtonSpec(
                tr("screen.daily_bounty.editor.cancel"),
                58, TEXT, () -> {
            clearEditFields();
            page = Page.LIST;
        });
        if (creatingTask) {
            drawBottomButtonRow(context, save, cancel);
        } else {
            drawBottomButtonRow(context, save, cancel,
                    new ButtonSpec(tr("screen.daily_bounty.editor.delete_task"),
                            70, RED, () -> openDelete(selectedIndex)));
        }
    }

    private void drawEditFieldLabels(GuiGraphicsExtractor context) {
        int viewportTop = editViewportTop();
        int viewportBottom = editViewportBottom();
        for (EditField editField : editFields) {
            int labelY = editField.field().getY() - 11;
            if (labelY + 9 >= viewportTop && labelY < viewportBottom) {
                drawText(context, editField.label(), editField.field().getX(), labelY, MUTED);
            }
        }
    }

    private void drawEditSelectorButtons(
            GuiGraphicsExtractor context, int viewportTop, int viewportBottom) {
        drawSelectorButtonForField(context, typeField, viewportTop, viewportBottom,
                tr("screen.daily_bounty.editor.choose_type"), this::openTypeSelector);
        drawSelectorButtonForField(context, categoryField, viewportTop, viewportBottom,
                tr("screen.daily_bounty.editor.choose_category"), this::openCategorySelector);
        drawSelectorButtonForField(context, targetField, viewportTop, viewportBottom,
                tr("screen.daily_bounty.editor.choose_target"), this::openTargetSelector);
        drawSelectorButtonForField(context, rewardPoolField, viewportTop, viewportBottom,
                tr("screen.daily_bounty.editor.choose_reward_pool"),
                this::openRewardPoolSelector);
    }

    private void drawSelectorButtonForField(
            GuiGraphicsExtractor context,
            EditBox field,
            int viewportTop,
            int viewportBottom,
            String label,
            Runnable action) {
        if (field == null || !isFieldVisible(field, viewportTop, viewportBottom)) {
            return;
        }
        int buttonX = field.getX() + field.getWidth() + SELECT_BUTTON_GAP;
        int buttonY = field.getY();
        int maxRight = contentLeft() + contentWidth() - scrollbarReserve();
        if (buttonX + SELECT_BUTTON_WIDTH > maxRight) {
            return;
        }
        button(context, buttonX, buttonY, SELECT_BUTTON_WIDTH, FIELD_HEIGHT,
                label, TEAL, action);
    }

    private void drawDeleteConfirm(GuiGraphicsExtractor context) {
        int x = contentLeft();
        int y = contentTop();
        int w = contentWidth();
        drawText(context, tr("screen.daily_bounty.editor.confirm_delete_title"), x, y, RED);
        if (pendingDelete != null) {
            drawText(context, tr("screen.daily_bounty.editor.task_id")
                    + "：" + pendingDelete.id(), x, y + 28, TEXT);
            drawClippedText(context, tr("screen.daily_bounty.editor.task_title")
                            + "：" + pendingDelete.title(),
                    x, y + 43, w, MUTED);
            drawWrapped(context, tr("screen.daily_bounty.editor.delete_hint"),
                    x, y + 66, w, GOLD, 2);
        }
        drawBottomButtonRow(context,
                new ButtonSpec(tr("screen.daily_bounty.editor.confirm_delete"),
                        82, RED, this::confirmDelete),
                new ButtonSpec(tr("screen.daily_bounty.editor.cancel"),
                        58, TEXT, () -> page = Page.LIST));
    }

    private void drawClearPoolConfirm(GuiGraphicsExtractor context) {
        int x = contentLeft();
        int y = contentTop();
        int w = contentWidth();
        drawText(context, tr("screen.daily_bounty.editor.confirm_clear_title"), x, y, RED);
        drawText(context, tr("screen.daily_bounty.editor.clear_target")
                + "：" + periodName(pendingClearPeriod), x, y + 28, TEXT);
        drawText(context, tr("screen.daily_bounty.editor.clear_count")
                + "：" + pendingClearCount, x, y + 43, GOLD);
        drawWrapped(context, tr("screen.daily_bounty.editor.clear_hint"),
                x, y + 66, w, GOLD, 3);
        drawBottomButtonRow(context,
                new ButtonSpec(tr("screen.daily_bounty.editor.confirm_clear"),
                        82, RED, this::confirmClearPool),
                new ButtonSpec(tr("screen.daily_bounty.editor.cancel"),
                        58, TEXT, () -> page = Page.LIST));
    }

    private void drawTypeSelector(GuiGraphicsExtractor context) {
        ensureEditFields();
        drawSelectorPage(context,
                tr("screen.daily_bounty.editor.choose_type"),
                typeOptions(),
                typeField == null ? "" : typeField.getValue(),
                SELECTOR_ROW_HEIGHT);
    }

    private void drawCategorySelector(GuiGraphicsExtractor context) {
        ensureEditFields();
        drawSelectorPage(context,
                tr("screen.daily_bounty.editor.choose_category"),
                categoryOptions(),
                categoryField == null ? "" : categoryField.getValue(),
                SELECTOR_ROW_HEIGHT);
    }

    private void drawRewardPoolSelector(GuiGraphicsExtractor context) {
        ensureEditFields();
        drawSelectorPage(context,
                tr("screen.daily_bounty.editor.choose_reward_pool"),
                rewardPoolOptions(),
                rewardPoolField == null ? "" : rewardPoolField.getValue(),
                REWARD_POOL_ROW_HEIGHT);
    }

    private void drawSelectorPage(
            GuiGraphicsExtractor context,
            String title,
            List<SelectorOption> options,
            String currentValue,
            int rowHeight) {
        int x = contentLeft();
        int y = contentTop();
        int w = contentWidth();
        drawClippedText(context, title, x, y, Math.max(30, w - 88), GOLD);
        button(context, x + w - 76, y - 3, 76, 17,
                tr("screen.daily_bounty.editor.back_to_edit"), TEXT,
                this::returnToEditPage);
        drawClippedText(context, tr("screen.daily_bounty.editor.current_value")
                        + "：" + (currentValue == null ? "" : currentValue),
                x, y + 13, w, MUTED);

        int listTop = selectorViewportTop();
        int listHeight = Math.max(0, selectorViewportBottom() - listTop);
        int contentHeight = options.size() * rowHeight;
        int maxScroll = Math.max(0, contentHeight - listHeight);
        selectorScrollOffset = Math.max(0, Math.min(selectorScrollOffset, maxScroll));
        int listWidth = w - (maxScroll > 0 ? 7 : 0);

        context.enableScissor(x, listTop, x + listWidth, listTop + listHeight);
        try {
            if (options.isEmpty()) {
                drawWrapped(context,
                        tr("screen.daily_bounty.editor.no_reward_pools"),
                        x, listTop + 8, listWidth, MUTED, 2);
            }
            for (int index = 0; index < options.size(); index++) {
                int rowY = listTop + index * rowHeight - selectorScrollOffset;
                if (rowY + rowHeight < listTop) {
                    continue;
                }
                if (rowY > listTop + listHeight) {
                    break;
                }
                drawSelectorRow(context, options.get(index), x, rowY,
                        listWidth - 4, rowHeight);
            }
        } finally {
            context.disableScissor();
        }
        if (maxScroll > 0) {
            drawScrollbar(context, x + w - 3, listTop, listHeight,
                    selectorScrollOffset, maxScroll, contentHeight);
        }
    }

    private void drawSelectorRow(
            GuiGraphicsExtractor context,
            SelectorOption option,
            int x,
            int y,
            int rowWidth,
            int rowHeight) {
        context.fill(x, y, x + rowWidth, y + rowHeight - 3, CARD);
        int selectWidth = Math.min(50, Math.max(34, rowWidth / 4));
        int textWidth = Math.max(20, rowWidth - selectWidth - 14);
        drawClippedText(context, option.display() + "  " + option.value(),
                x + 6, y + 5, textWidth, TEXT);
        if (!option.summary().isBlank()) {
            drawClippedText(context, option.summary(), x + 6, y + 18,
                    textWidth, MUTED);
        }
        button(context, x + rowWidth - selectWidth - 4, y + 7,
                selectWidth, 17,
                tr("screen.daily_bounty.editor.select"), GREEN,
                () -> selectOption(option.value()));
    }

    private void drawRewardPoolManage(GuiGraphicsExtractor context) {
        int x = contentLeft();
        int y = contentTop();
        int w = contentWidth();
        drawClippedText(context, tr("screen.daily_bounty.editor.reward_pool_manage"),
                x, y, Math.max(30, w - 150), GOLD);
        button(context, x + w - 142, y - 3, 72, 17,
                tr("screen.daily_bounty.editor.new_reward_pool"), GREEN,
                this::openNewRewardPool);
        button(context, x + w - 64, y - 3, 64, 17,
                tr("screen.daily_bounty.editor.back"), TEXT,
                () -> page = Page.HOME);
        int bulkY = y + 19;
        int bulkWidth = Math.max(42, (w - 12) / 3);
        button(context, x, bulkY, bulkWidth, 17,
                tr("screen.daily_bounty.editor.delete_unused_pools"), RED,
                () -> openBulkDelete(BulkDeleteAction.DELETE_UNUSED));
        button(context, x + bulkWidth + 6, bulkY, bulkWidth, 17,
                tr("screen.daily_bounty.editor.clear_root_pools"), RED,
                () -> openBulkDelete(BulkDeleteAction.CLEAR_ROOT));
        button(context, x + (bulkWidth + 6) * 2, bulkY,
                Math.max(38, w - (bulkWidth + 6) * 2), 17,
                tr("screen.daily_bounty.editor.clear_profile_pools"), RED,
                () -> openBulkDelete(BulkDeleteAction.CLEAR_PROFILE));

        List<ManagedRewardPool> pools = managedRewardPools();
        int listTop = y + 42;
        int listHeight = viewportHeightFrom(listTop);
        int contentHeight = pools.size() * POOL_ROW_HEIGHT;
        int maxScroll = Math.max(0, contentHeight - listHeight);
        rewardPoolScrollOffset = Math.max(0, Math.min(rewardPoolScrollOffset, maxScroll));
        int listWidth = w - (maxScroll > 0 ? 7 : 0);
        context.enableScissor(x, listTop, x + listWidth, listTop + listHeight);
        try {
            if (pools.isEmpty()) {
                drawWrapped(context,
                        tr("screen.daily_bounty.editor.no_reward_pools"),
                        x, listTop + 8, listWidth, MUTED, 2);
            }
            for (int index = 0; index < pools.size(); index++) {
                int rowY = listTop + index * POOL_ROW_HEIGHT - rewardPoolScrollOffset;
                if (rowY + POOL_ROW_HEIGHT < listTop) {
                    continue;
                }
                if (rowY > listTop + listHeight) {
                    break;
                }
                drawRewardPoolRow(context, pools.get(index), x, rowY, listWidth - 4);
            }
        } finally {
            context.disableScissor();
        }
        if (maxScroll > 0) {
            drawScrollbar(context, x + w - 3, listTop, listHeight,
                    rewardPoolScrollOffset, maxScroll, contentHeight);
        }
    }

    private void drawRewardPoolRow(
            GuiGraphicsExtractor context, ManagedRewardPool pool, int x, int y, int rowWidth) {
        context.fill(x, y, x + rowWidth, y + POOL_ROW_HEIGHT - 3, CARD);
        int buttonSpace = 90;
        drawClippedText(context, pool.entry().name(),
                x + 6, y + 5, rowWidth - buttonSpace - 12, TEXT);
        drawClippedText(context, sourceLabel(pool),
                x + 6, y + 18, rowWidth - buttonSpace - 12,
                pool.source() == PoolSource.PROFILE ? GOLD : GREEN);
        drawClippedText(context, rewardSummary(pool.entry().rewards()),
                x + 6, y + 31, rowWidth - buttonSpace - 12, MUTED);
        button(context, x + rowWidth - 84, y + 14, 38, 17,
                tr("screen.daily_bounty.editor.edit"), GREEN,
                () -> openEditRewardPool(pool));
        button(context, x + rowWidth - 42, y + 14, 38, 17,
                tr("screen.daily_bounty.editor.delete"), RED,
                () -> openDeleteRewardPool(pool));
    }

    private void drawRewardPoolEdit(
            GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) {
        ensureRewardPoolFields();
        int x = contentLeft();
        int y = contentTop();
        int w = contentWidth();
        int viewportTop = rewardEditViewportTop();
        int viewportBottom = contentBottom();
        int viewportHeight = Math.max(1, viewportBottom - viewportTop);
        int contentHeight = rewardPoolEditContentHeight();
        int maxScroll = Math.max(0, contentHeight - viewportHeight);
        rewardEditScrollOffset = Math.max(0, Math.min(rewardEditScrollOffset, maxScroll));
        updateRewardPoolFieldLayout();

        drawClippedText(context, creatingRewardPool
                ? tr("screen.daily_bounty.editor.new_reward_pool")
                : tr("screen.daily_bounty.editor.edit_reward_pool"), x, y, w, GOLD);
        drawClippedText(context, rewardPoolEditStatusText(),
                x + Math.min(110, w / 2), y, Math.max(40, w - Math.min(110, w / 2)), MUTED);

        int listTop = viewportTop + rewardListLogicalTop() - rewardEditScrollOffset;
        int listWidth = w - (maxScroll > 0 ? scrollbarReserve() : 0);
        context.enableScissor(x, viewportTop, x + listWidth, viewportBottom);
        try {
            drawRewardPoolEditControls(context, mouseX, mouseY, delta,
                    viewportTop, viewportBottom);
            if (editingRewards.isEmpty()) {
                if (isRectVisible(listTop + 8, 20, viewportTop, viewportBottom)) {
                    drawWrapped(context,
                            tr("screen.daily_bounty.editor.empty_rewards"),
                            x, listTop + 8, listWidth, MUTED, 2);
                }
            }
            for (int index = 0; index < editingRewards.size(); index++) {
                int rowY = listTop + index * REWARD_ROW_HEIGHT;
                if (rowY + REWARD_ROW_HEIGHT < viewportTop) {
                    continue;
                }
                if (rowY > viewportBottom) {
                    break;
                }
                drawRewardEditRow(context, editingRewards.get(index), index,
                        x, rowY, listWidth - 4);
            }
        } finally {
            context.disableScissor();
        }
        if (maxScroll > 0) {
            drawScrollbar(context, x + w - 3, viewportTop, viewportHeight,
                    rewardEditScrollOffset, maxScroll, contentHeight);
        }

        drawBottomButtonRow(context,
                new ButtonSpec(tr("screen.daily_bounty.editor.save_temporary"),
                        112, GREEN, this::saveRewardPoolDraft),
                new ButtonSpec(tr("screen.daily_bounty.editor.cancel"),
                        58, TEXT, () -> {
                    clearRewardPoolEdit();
                    page = Page.REWARD_POOL_MANAGE;
                }));
    }

    private void drawRewardPoolEditControls(
            GuiGraphicsExtractor context,
            int mouseX,
            int mouseY,
            float delta,
            int viewportTop,
            int viewportBottom) {
        int x = contentLeft();
        int w = contentWidth() - scrollbarReserve();
        if (isRectVisible(poolIdField.getY() - 11, FIELD_HEIGHT + 11,
                viewportTop, viewportBottom)) {
            drawText(context, tr("screen.daily_bounty.editor.reward_pool_id"),
                    poolIdField.getX(), poolIdField.getY() - 11, MUTED);
            poolIdField.extractWidgetRenderState(context, mouseX, mouseY, delta);
        }
        if (creatingRewardPool) {
            int sourceY = poolIdField.getY() + FIELD_HEIGHT + 5;
            if (isRectVisible(sourceY, BUTTON_HEIGHT, viewportTop, viewportBottom)) {
                int sourceWidth = Math.max(1, (w - BUTTON_GAP) / 2);
                button(context, x, sourceY, sourceWidth, BUTTON_HEIGHT,
                        tr("screen.daily_bounty.editor.new_to_root"),
                        newRewardPoolSource == PoolSource.ROOT ? GREEN : TEXT,
                        () -> newRewardPoolSource = PoolSource.ROOT);
                button(context, x + sourceWidth + BUTTON_GAP, sourceY,
                        Math.max(1, w - sourceWidth - BUTTON_GAP),
                        BUTTON_HEIGHT,
                        tr("screen.daily_bounty.editor.new_to_profile"),
                        newRewardPoolSource == PoolSource.PROFILE ? GREEN : TEXT,
                        () -> newRewardPoolSource = PoolSource.PROFILE);
            }
        }
        if (isRectVisible(rewardItemField.getY() - 11, FIELD_HEIGHT + 11,
                viewportTop, viewportBottom)) {
            drawText(context, tr("screen.daily_bounty.editor.reward_item_id"),
                    rewardItemField.getX(), rewardItemField.getY() - 11, MUTED);
            rewardItemField.extractWidgetRenderState(context, mouseX, mouseY, delta);
            button(context, rewardItemField.getX() + rewardItemField.getWidth()
                            + SELECT_BUTTON_GAP, rewardItemField.getY(),
                    SELECT_BUTTON_WIDTH, FIELD_HEIGHT,
                    tr("screen.daily_bounty.editor.choose_item"), TEAL,
                    this::openItemSelector);
        }
        if (isRectVisible(rewardAmountField.getY() - 11, FIELD_HEIGHT + 11,
                viewportTop, viewportBottom)) {
            drawText(context, tr("screen.daily_bounty.editor.reward_amount"),
                    rewardAmountField.getX(), rewardAmountField.getY() - 11, MUTED);
            rewardAmountField.extractWidgetRenderState(context, mouseX, mouseY, delta);
        }
        if (isRectVisible(xpAmountField.getY() - 11, FIELD_HEIGHT + 11,
                viewportTop, viewportBottom)) {
            drawText(context, tr("screen.daily_bounty.editor.xp_amount"),
                    xpAmountField.getX(), xpAmountField.getY() - 11, MUTED);
            xpAmountField.extractWidgetRenderState(context, mouseX, mouseY, delta);
        }
        int actionY = viewportTop + rewardActionLogicalY() - rewardEditScrollOffset;
        if (isRectVisible(actionY, BUTTON_HEIGHT, viewportTop, viewportBottom)) {
            drawRewardActionButtons(context, x, actionY, w);
        }
    }

    private void drawRewardActionButtons(
            GuiGraphicsExtractor context, int x, int y, int rowWidth) {
        int totalGap = BUTTON_GAP * 5;
        int slot = Math.max(1, (rowWidth - totalGap) / 6);
        int cursor = x;
        button(context, cursor, y, slot, BUTTON_HEIGHT,
                tr("screen.daily_bounty.editor.add_item_reward"), GREEN,
                this::addItemReward);
        cursor += slot + BUTTON_GAP;
        button(context, cursor, y, slot, BUTTON_HEIGHT,
                editingXpRewardIndex >= 0
                        ? tr("screen.daily_bounty.editor.update_xp_reward")
                        : tr("screen.daily_bounty.editor.add_xp_reward"), GOLD,
                this::addXpReward);
        cursor += slot + BUTTON_GAP;
        button(context, cursor, y, slot, BUTTON_HEIGHT, "+10", TEXT,
                () -> xpAmountField.setValue("10"));
        cursor += slot + BUTTON_GAP;
        button(context, cursor, y, slot, BUTTON_HEIGHT, "+50", TEXT,
                () -> xpAmountField.setValue("50"));
        cursor += slot + BUTTON_GAP;
        button(context, cursor, y, slot, BUTTON_HEIGHT, "+100", TEXT,
                () -> xpAmountField.setValue("100"));
        cursor += slot + BUTTON_GAP;
        button(context, cursor, y,
                Math.max(1, rowWidth - (cursor - x)), BUTTON_HEIGHT, "+500", TEXT,
                () -> xpAmountField.setValue("500"));
    }

    private void drawRewardEditRow(
            GuiGraphicsExtractor context,
            BountyEditorSnapshot.RewardEntry reward,
            int index,
            int x,
            int y,
            int rowWidth) {
        context.fill(x, y, x + rowWidth, y + REWARD_ROW_HEIGHT - 3, CARD);
        drawClippedText(context, rewardText(reward), x + 6, y + 8,
                rowWidth - 92, TEXT);
        if ("xp".equalsIgnoreCase(reward.type())) {
            button(context, x + rowWidth - 84, y + 5, 38, 17,
                    tr("screen.daily_bounty.editor.edit"), GOLD,
                    () -> editXpReward(index));
        }
        button(context, x + rowWidth - 42, y + 5, 38, 17,
                tr("screen.daily_bounty.editor.delete"), RED,
                () -> removeEditingReward(index));
    }

    private void drawRewardPoolDeleteConfirm(GuiGraphicsExtractor context) {
        int x = contentLeft();
        int y = contentTop();
        int w = contentWidth();
        drawText(context, tr("screen.daily_bounty.editor.confirm_delete_pool_title"),
                x, y, RED);
        List<BountyEditorSnapshot.RewardPoolEntry> pools =
                rewardPoolsForSource(pendingDeleteRewardPoolSource);
        if (pendingDeleteRewardPoolIndex >= 0
                && pendingDeleteRewardPoolIndex < pools.size()) {
            BountyEditorSnapshot.RewardPoolEntry pool =
                    pools.get(pendingDeleteRewardPoolIndex);
            drawText(context, tr("screen.daily_bounty.editor.reward_pool_id")
                    + "：" + pool.name(), x, y + 28, TEXT);
            drawText(context, tr("screen.daily_bounty.editor.reward_pool_source")
                    + "：" + sourceName(pendingDeleteRewardPoolSource),
                    x, y + 43, MUTED);
            drawWrapped(context, tr("screen.daily_bounty.editor.delete_pool_hint")
                            + " " + referenceWarning(pool.name(), pendingDeleteRewardPoolSource),
                    x, y + 62, w, GOLD, 3);
        }
        drawBottomButtonRow(context,
                new ButtonSpec(tr("screen.daily_bounty.editor.confirm_delete"),
                        82, RED, this::confirmDeleteRewardPool),
                new ButtonSpec(tr("screen.daily_bounty.editor.cancel"),
                        58, TEXT, () -> page = Page.REWARD_POOL_MANAGE));
    }

    private void drawBulkDeleteConfirm(GuiGraphicsExtractor context) {
        int x = contentLeft();
        int y = contentTop();
        int w = contentWidth();
        drawText(context, tr("screen.daily_bounty.editor.confirm_bulk_pool_title"),
                x, y, RED);
        BulkDeleteSummary summary = bulkDeleteSummary(pendingBulkDeleteAction);
        drawWrapped(context, summary.title(), x, y + 24, w, GOLD, 2);
        drawText(context, tr("screen.daily_bounty.editor.bulk_delete_total")
                + "：" + summary.total(), x, y + 50, TEXT);
        drawText(context, tr("screen.daily_bounty.editor.bulk_delete_referenced")
                + "：" + summary.referenced(), x, y + 65, summary.referenced() > 0 ? RED : MUTED);
        drawWrapped(context, tr("screen.daily_bounty.editor.bulk_delete_preview")
                        + "：" + summary.preview(),
                x, y + 82, w, MUTED, 3);
        drawBottomButtonRow(context,
                new ButtonSpec(tr("screen.daily_bounty.editor.confirm_delete"),
                        82, RED, this::confirmBulkDelete),
                new ButtonSpec(tr("screen.daily_bounty.editor.cancel"),
                        58, TEXT, () -> page = Page.REWARD_POOL_MANAGE));
    }

    private void drawItemSelector(
            GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) {
        ensureRewardPoolFields();
        ensureItemSearchField();
        int x = contentLeft();
        int y = contentTop();
        int w = contentWidth();
        drawClippedText(context, tr("screen.daily_bounty.editor.choose_item"),
                x, y, Math.max(30, w - 80), GOLD);
        button(context, x + w - 76, y - 3, 76, 17,
                tr("screen.daily_bounty.editor.back_to_edit"), TEXT,
                this::returnToRewardPoolEdit);
        drawText(context, tr("screen.daily_bounty.editor.search"),
                itemSearchField.getX(), itemSearchField.getY() - 11, MUTED);
        itemSearchField.extractWidgetRenderState(context, mouseX, mouseY, delta);

        List<ItemOption> options = itemOptions();
        int listTop = itemSearchField.getY() + FIELD_HEIGHT + 8;
        int listHeight = viewportHeightFrom(listTop);
        int contentHeight = options.size() * ITEM_ROW_HEIGHT;
        int maxScroll = Math.max(0, contentHeight - listHeight);
        itemSelectorScrollOffset = Math.max(0, Math.min(itemSelectorScrollOffset, maxScroll));
        int listWidth = w - (maxScroll > 0 ? 7 : 0);
        context.enableScissor(x, listTop, x + listWidth, listTop + listHeight);
        try {
            for (int index = 0; index < options.size(); index++) {
                int rowY = listTop + index * ITEM_ROW_HEIGHT - itemSelectorScrollOffset;
                if (rowY + ITEM_ROW_HEIGHT < listTop) {
                    continue;
                }
                if (rowY > listTop + listHeight) {
                    break;
                }
                drawItemRow(context, options.get(index), x, rowY, listWidth - 4);
            }
        } finally {
            context.disableScissor();
        }
        if (maxScroll > 0) {
            drawScrollbar(context, x + w - 3, listTop, listHeight,
                    itemSelectorScrollOffset, maxScroll, contentHeight);
        }
    }

    private void drawItemRow(
            GuiGraphicsExtractor context, ItemOption option, int x, int y, int rowWidth) {
        context.fill(x, y, x + rowWidth, y + ITEM_ROW_HEIGHT - 3, CARD);
        int selectWidth = 42;
        drawClippedText(context, option.displayName() + "  " + option.id(),
                x + 6, y + 7, rowWidth - selectWidth - 12, TEXT);
        button(context, x + rowWidth - selectWidth - 4, y + 4, selectWidth, 17,
                tr("screen.daily_bounty.editor.select"), GREEN,
                () -> selectItem(option.id()));
    }

    private void drawTargetSelector(
            GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) {
        ensureEditFields();
        ensureTargetSearchField();
        int x = contentLeft();
        int y = contentTop();
        int w = contentWidth();
        drawClippedText(context, targetSelectorTitle(),
                x, y, Math.max(30, w - 80), GOLD);
        button(context, x + w - 76, y - 3, 76, 17,
                tr("screen.daily_bounty.editor.back_to_edit"), TEXT,
                this::returnToEditPage);
        drawClippedText(context, tr("screen.daily_bounty.editor.current_target")
                        + "：" + (targetField == null ? "" : targetField.getValue()),
                x, y + 13, w, MUTED);
        if (targetSelectorMode == TargetSelectorMode.CROP) {
            int toggleY = y + 26;
            int half = Math.max(50, (w - 6) / 2);
            button(context, x, toggleY, half, 17,
                    tr("screen.daily_bounty.editor.stable_crops"),
                    cropSelectorAllBlocks ? TEXT : GREEN,
                    () -> {
                        cropSelectorAllBlocks = false;
                        itemSelectorScrollOffset = 0;
                    });
            button(context, x + half + 6, toggleY,
                    Math.max(50, w - half - 6), 17,
                    tr("screen.daily_bounty.editor.all_blocks"),
                    cropSelectorAllBlocks ? GOLD : TEXT,
                    () -> {
                        cropSelectorAllBlocks = true;
                        itemSelectorScrollOffset = 0;
                    });
        } else if (targetSelectorMode == TargetSelectorMode.FISHING) {
            drawClippedText(context, tr("screen.daily_bounty.editor.fishing_target_note"),
                    x, y + 26, w, GOLD);
        } else if (targetSelectorMode == TargetSelectorMode.TRADE) {
            drawClippedText(context, tr("screen.daily_bounty.editor.trade_target_note"),
                    x, y + 26, w, GOLD);
        }
        drawText(context, tr("screen.daily_bounty.editor.search_target"),
                targetSearchField.getX(), targetSearchField.getY() - 11, MUTED);
        targetSearchField.extractWidgetRenderState(context, mouseX, mouseY, delta);

        List<TargetOption> options = targetOptions();
        int listTop = targetSearchField.getY() + FIELD_HEIGHT + 8;
        int listHeight = viewportHeightFrom(listTop);
        int contentHeight = options.size() * TARGET_ROW_HEIGHT;
        int maxScroll = Math.max(0, contentHeight - listHeight);
        itemSelectorScrollOffset = Math.max(0, Math.min(itemSelectorScrollOffset, maxScroll));
        int listWidth = w - (maxScroll > 0 ? 7 : 0);
        context.enableScissor(x, listTop, x + listWidth, listTop + listHeight);
        try {
            if (options.isEmpty()) {
                drawWrapped(context, tr("screen.daily_bounty.editor.no_target_choices"),
                        x, listTop + 8, listWidth, MUTED, 2);
            }
            for (int index = 0; index < options.size(); index++) {
                int rowY = listTop + index * TARGET_ROW_HEIGHT - itemSelectorScrollOffset;
                if (rowY + TARGET_ROW_HEIGHT < listTop) {
                    continue;
                }
                if (rowY > listTop + listHeight) {
                    break;
                }
                drawTargetRow(context, options.get(index), x, rowY, listWidth - 4);
            }
        } finally {
            context.disableScissor();
        }
        if (maxScroll > 0) {
            drawScrollbar(context, x + w - 3, listTop, listHeight,
                    itemSelectorScrollOffset, maxScroll, contentHeight);
        }
    }

    private void drawTargetRow(
            GuiGraphicsExtractor context, TargetOption option, int x, int y, int rowWidth) {
        context.fill(x, y, x + rowWidth, y + TARGET_ROW_HEIGHT - 3, CARD);
        int selectWidth = 48;
        int textWidth = Math.max(20, rowWidth - selectWidth - 14);
        drawClippedText(context, option.displayName() + "  " + option.id(),
                x + 6, y + 5, textWidth, TEXT);
        drawClippedText(context, tr("screen.daily_bounty.editor.source")
                        + "：" + option.namespace() + option.warning(),
                x + 6, y + 18, textWidth, option.warning().isBlank() ? MUTED : GOLD);
        Runnable action = () -> selectTarget(option.id());
        clickAreas.add(new ClickArea(x, y, Math.max(1, rowWidth - selectWidth - 4),
                TARGET_ROW_HEIGHT - 3,
                tr("screen.daily_bounty.editor.click_select"), action));
        button(context, x + rowWidth - selectWidth - 4, y + 6, selectWidth, 17,
                tr("screen.daily_bounty.editor.select"), GREEN, action);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent click, boolean doubled) {
        double mouseX = click.x();
        double mouseY = click.y();
        int button = click.button();
        if (button == 0) {
            for (int index = clickAreas.size() - 1; index >= 0; index--) {
                ClickArea area = clickAreas.get(index);
                if (area.contains(mouseX, mouseY)) {
                    clearEditorFocus();
                    area.action().run();
                    return true;
                }
            }
        }

        if (page == Page.EDIT && isMouseInEditViewport(mouseX, mouseY)) {
            updateEditFieldLayout();
            for (EditField editField : editFields) {
                EditBox field = editField.field();
                if (isFieldVisible(field, editViewportTop(), editViewportBottom())
                        && field.mouseClicked(click, doubled)) {
                    setFocusedField(field);
                    return true;
                }
            }
        }
        if (page == Page.REWARD_POOL_EDIT
                && isMouseInRewardEditViewport(mouseX, mouseY)) {
            updateRewardPoolFieldLayout();
            int viewportTop = rewardEditViewportTop();
            int viewportBottom = contentBottom();
            if (poolIdField != null
                    && isFieldVisible(poolIdField, viewportTop, viewportBottom)
                    && poolIdField.mouseClicked(click, doubled)) {
                setFocusedField(poolIdField);
                return true;
            }
            if (rewardItemField != null
                    && isFieldVisible(rewardItemField, viewportTop, viewportBottom)
                    && rewardItemField.mouseClicked(click, doubled)) {
                setFocusedField(rewardItemField);
                return true;
            }
            if (rewardAmountField != null
                    && isFieldVisible(rewardAmountField, viewportTop, viewportBottom)
                    && rewardAmountField.mouseClicked(click, doubled)) {
                setFocusedField(rewardAmountField);
                return true;
            }
            if (xpAmountField != null
                    && isFieldVisible(xpAmountField, viewportTop, viewportBottom)
                    && xpAmountField.mouseClicked(click, doubled)) {
                setFocusedField(xpAmountField);
                return true;
            }
        }
        if (page == Page.ITEM_SELECT && itemSearchField != null
                && itemSearchField.mouseClicked(click, doubled)) {
            setFocusedField(itemSearchField);
            return true;
        }
        if (page == Page.TARGET_SELECT && targetSearchField != null
                && targetSearchField.mouseClicked(click, doubled)) {
            setFocusedField(targetSearchField);
            return true;
        }
        clearEditorFocus();
        return true;
    }

    @Override
    public boolean mouseScrolled(
            double mouseX,
            double mouseY,
            double horizontalAmount,
            double verticalAmount) {
        if (page == Page.LIST && isMouseInListViewport(mouseX, mouseY)) {
            List<BountyEditorSnapshot.TaskEntry> tasks = tasksFor(period);
            int listHeight = viewportHeightFrom(listViewportTop());
            int maxScroll = Math.max(0, tasks.size() * ROW_HEIGHT - listHeight);
            int delta = scrollDelta(verticalAmount);
            setScroll(period, Math.max(0, Math.min(maxScroll, getScroll(period) + delta)));
            return maxScroll > 0;
        }
        if (page == Page.EDIT && isMouseInEditViewport(mouseX, mouseY)) {
            int maxScroll = Math.max(0, formContentHeight
                    - Math.max(1, editViewportBottom() - editViewportTop()));
            formScrollOffset = Math.max(0,
                    Math.min(maxScroll, formScrollOffset + scrollDelta(verticalAmount)));
            updateEditFieldLayout();
            return maxScroll > 0;
        }
        if (isSelectorPage(page) && isMouseInSelectorViewport(mouseX, mouseY)) {
            int maxScroll = maxSelectorScroll();
            selectorScrollOffset = Math.max(0,
                    Math.min(maxScroll, selectorScrollOffset + scrollDelta(verticalAmount)));
            return maxScroll > 0;
        }
        if (page == Page.REWARD_POOL_MANAGE && isMouseInRewardPoolViewport(mouseX, mouseY)) {
            int maxScroll = maxRewardPoolScroll();
            rewardPoolScrollOffset = Math.max(0,
                    Math.min(maxScroll, rewardPoolScrollOffset + scrollDelta(verticalAmount)));
            return maxScroll > 0;
        }
        if (page == Page.REWARD_POOL_EDIT && isMouseInRewardEditViewport(mouseX, mouseY)) {
            int maxScroll = maxRewardEditScroll();
            rewardEditScrollOffset = Math.max(0,
                    Math.min(maxScroll, rewardEditScrollOffset + scrollDelta(verticalAmount)));
            return maxScroll > 0;
        }
        if (page == Page.ITEM_SELECT && isMouseInItemSelectorViewport(mouseX, mouseY)) {
            int maxScroll = maxItemSelectorScroll();
            itemSelectorScrollOffset = Math.max(0,
                    Math.min(maxScroll, itemSelectorScrollOffset + scrollDelta(verticalAmount)));
            return maxScroll > 0;
        }
        if (page == Page.TARGET_SELECT && isMouseInItemSelectorViewport(mouseX, mouseY)) {
            int maxScroll = maxTargetSelectorScroll();
            itemSelectorScrollOffset = Math.max(0,
                    Math.min(maxScroll, itemSelectorScrollOffset + scrollDelta(verticalAmount)));
            return maxScroll > 0;
        }
        return false;
    }

    @Override
    public boolean charTyped(CharacterEvent input) {
        if (focusedField != null && focusedField.charTyped(input)) {
            return true;
        }
        return false;
    }

    @Override
    public boolean keyPressed(KeyEvent input) {
        if (focusedField != null && focusedField.keyPressed(input)) {
            return true;
        }
        if (input.isCycleFocus() && page == Page.EDIT) {
            focusNextField();
            return true;
        }
        if (input.isEscape()) {
            if (page == Page.HOME && minecraft != null) {
                minecraft.gui.setScreen(null);
            } else if (isSelectorPage(page)) {
                returnToEditPage();
            } else if (page == Page.ITEM_SELECT) {
                returnToRewardPoolEdit();
            } else if (page == Page.TARGET_SELECT) {
                returnToEditPage();
            } else if (page == Page.REWARD_POOL_EDIT) {
                clearRewardPoolEdit();
                page = Page.REWARD_POOL_MANAGE;
            } else if (page == Page.REWARD_POOL_DELETE) {
                page = Page.REWARD_POOL_MANAGE;
            } else if (page == Page.REWARD_POOL_BULK_DELETE) {
                page = Page.REWARD_POOL_MANAGE;
            } else {
                clearEditorFocus();
                clearEditFields();
                page = page == Page.EDIT || page == Page.DELETE
                        || page == Page.CLEAR_POOL ? Page.LIST : Page.HOME;
            }
            return true;
        }
        return false;
    }

    private void openList(Period newPeriod) {
        period = newPeriod;
        page = Page.LIST;
        clearEditFields();
        clearRewardPoolEdit();
    }

    private void openNewTask() {
        selectedIndex = -1;
        creatingTask = true;
        formScrollOffset = 0;
        page = Page.EDIT;
        setupEditFields(defaultTask());
    }

    private void openEditTask(int index, boolean newTask) {
        selectedIndex = index;
        creatingTask = newTask;
        formScrollOffset = 0;
        page = Page.EDIT;
        setupEditFields(currentEditTask());
    }

    private void openDelete(int index) {
        List<BountyEditorSnapshot.TaskEntry> tasks = tasksFor(period);
        if (index < 0 || index >= tasks.size()) {
            return;
        }
        pendingDelete = tasks.get(index);
        pendingDeleteIndex = index;
        pendingDeletePeriod = period;
        clearEditorFocus();
        page = Page.DELETE;
    }

    private void openClearPoolConfirm() {
        pendingClearPeriod = period;
        pendingClearCount = tasksFor(period).size();
        clearEditorFocus();
        page = Page.CLEAR_POOL;
    }

    private void openRewardPoolManage() {
        clearEditFields();
        clearRewardPoolEdit();
        rewardPoolScrollOffset = 0;
        page = Page.REWARD_POOL_MANAGE;
    }

    private void openNewRewardPool() {
        creatingRewardPool = true;
        editingRewardPoolIndex = -1;
        editingRewardPoolSource = PoolSource.ROOT;
        newRewardPoolSource = PoolSource.ROOT;
        editingXpRewardIndex = -1;
        editingRewards.clear();
        rewardEditScrollOffset = 0;
        page = Page.REWARD_POOL_EDIT;
        setupRewardPoolFields(new BountyEditorSnapshot.RewardPoolEntry(
                uniqueRewardPoolId(), List.of(), "root", true));
    }

    private void openEditRewardPool(ManagedRewardPool pool) {
        List<BountyEditorSnapshot.RewardPoolEntry> pools =
                rewardPoolsForSource(pool.source());
        int index = pool.index();
        if (index < 0 || index >= pools.size()) {
            return;
        }
        creatingRewardPool = false;
        editingRewardPoolIndex = index;
        editingRewardPoolSource = pool.source();
        rewardEditScrollOffset = 0;
        page = Page.REWARD_POOL_EDIT;
        setupRewardPoolFields(pools.get(index));
    }

    private void openDeleteRewardPool(ManagedRewardPool pool) {
        List<BountyEditorSnapshot.RewardPoolEntry> pools =
                rewardPoolsForSource(pool.source());
        int index = pool.index();
        if (index < 0 || index >= pools.size()) {
            return;
        }
        pendingDeleteRewardPoolIndex = index;
        pendingDeleteRewardPoolSource = pool.source();
        clearEditorFocus();
        page = Page.REWARD_POOL_DELETE;
    }

    private void openBulkDelete(BulkDeleteAction action) {
        pendingBulkDeleteAction = action;
        clearEditorFocus();
        page = Page.REWARD_POOL_BULK_DELETE;
    }

    private void openTypeSelector() {
        ensureEditFields();
        clearEditorFocus();
        selectorScrollOffset = 0;
        page = Page.TYPE_SELECT;
    }

    private void openCategorySelector() {
        ensureEditFields();
        clearEditorFocus();
        selectorScrollOffset = 0;
        page = Page.CATEGORY_SELECT;
    }

    private void openRewardPoolSelector() {
        ensureEditFields();
        clearEditorFocus();
        selectorScrollOffset = 0;
        page = Page.REWARD_POOL_SELECT;
    }

    private void openTargetSelector() {
        ensureEditFields();
        TargetSelectorMode mode = targetSelectorModeForType();
        if (mode == null) {
            statusMessage = tr("screen.daily_bounty.editor.unknown_target_type");
            return;
        }
        targetSelectorMode = mode;
        cropSelectorAllBlocks = false;
        clearEditorFocus();
        itemSelectorScrollOffset = 0;
        page = Page.TARGET_SELECT;
        ensureTargetSearchField();
        setFocusedField(targetSearchField);
    }

    private void returnToEditPage() {
        ensureEditFields();
        clearEditorFocus();
        selectorScrollOffset = 0;
        page = Page.EDIT;
        updateEditFieldLayout();
    }

    private void returnToRewardPoolEdit() {
        ensureRewardPoolFields();
        clearEditorFocus();
        itemSelectorScrollOffset = 0;
        page = Page.REWARD_POOL_EDIT;
        updateRewardPoolFieldLayout();
    }

    private void selectOption(String value) {
        ensureEditFields();
        if (page == Page.TYPE_SELECT && typeField != null) {
            typeField.setValue(value);
        } else if (page == Page.CATEGORY_SELECT && categoryField != null) {
            categoryField.setValue(value);
        } else if (page == Page.REWARD_POOL_SELECT && rewardPoolField != null) {
            rewardPoolField.setValue(value);
        }
        returnToEditPage();
    }

    private void confirmDelete() {
        List<BountyEditorSnapshot.TaskEntry> tasks = tasksFor(pendingDeletePeriod);
        if (pendingDeleteIndex >= 0 && pendingDeleteIndex < tasks.size()) {
            tasks.remove(pendingDeleteIndex);
        }
        pendingDelete = null;
        pendingDeleteIndex = -1;
        period = pendingDeletePeriod;
        page = Page.LIST;
        clampScrollOffsets();
    }

    private void confirmClearPool() {
        tasksFor(pendingClearPeriod).clear();
        period = pendingClearPeriod;
        page = Page.LIST;
        selectedIndex = -1;
        pendingClearCount = 0;
        statusMessage = periodName(period)
                + "已清空临时任务列表，点击首页“"
                + tr("screen.daily_bounty.editor.save_config")
                + "”后写入文件。";
        clampScrollOffsets();
    }

    private void confirmDeleteRewardPool() {
        List<BountyEditorSnapshot.RewardPoolEntry> pools =
                rewardPoolsForSource(pendingDeleteRewardPoolSource);
        if (pendingDeleteRewardPoolIndex >= 0
                && pendingDeleteRewardPoolIndex < pools.size()) {
            pools.remove(pendingDeleteRewardPoolIndex);
        }
        pendingDeleteRewardPoolIndex = -1;
        page = Page.REWARD_POOL_MANAGE;
        clampRewardPoolScroll();
    }

    private void confirmBulkDelete() {
        Set<String> referenced = referencedRewardPools();
        switch (pendingBulkDeleteAction) {
            case DELETE_UNUSED -> {
                rootRewardPools.removeIf(pool -> !referenced.contains(pool.name()));
                profileRewardPools.removeIf(pool -> !referenced.contains(pool.name()));
            }
            case CLEAR_ROOT -> rootRewardPools.clear();
            case CLEAR_PROFILE -> profileRewardPools.clear();
        }
        page = Page.REWARD_POOL_MANAGE;
        clampRewardPoolScroll();
    }

    private void saveEditToDraft() {
        String error = validateFields();
        if (!error.isBlank()) {
            statusMessage = tr("screen.daily_bounty.editor.draft_save_failed")
                    + "：" + error;
            return;
        }
        BountyEditorSnapshot.TaskEntry original =
                !creatingTask && selectedIndex >= 0 && selectedIndex < tasksFor(period).size()
                        ? tasksFor(period).get(selectedIndex)
                        : null;
        BountyEditorSnapshot.TaskEntry entry = new BountyEditorSnapshot.TaskEntry(
                idField.getValue().trim(),
                titleField.getValue().trim(),
                descriptionField.getValue().trim(),
                typeField.getValue().trim(),
                categoryField.getValue().trim(),
                targetField.getValue().trim(),
                parsePositiveInt(amountField.getValue(), 1),
                rewardPoolField.getValue().trim(),
                reputationField.getValue().trim(),
                original == null ? List.of() : original.directRewards());
        List<BountyEditorSnapshot.TaskEntry> tasks = tasksFor(period);
        if (creatingTask) {
            tasks.add(entry);
        } else if (selectedIndex >= 0 && selectedIndex < tasks.size()) {
            tasks.set(selectedIndex, entry);
        }
        statusMessage = tr("screen.daily_bounty.editor.draft_saved");
        clearEditFields();
        page = Page.LIST;
    }

    private String validateFields() {
        ensureEditFields();
        if (!idField.getValue().matches("[a-z0-9_\\-.]+")) {
            return "任务ID 只能包含小写字母、数字、_、-、.";
        }
        if (titleField.getValue().isBlank()
                || descriptionField.getValue().isBlank()
                || targetField.getValue().isBlank()) {
            return "任务标题 / 任务说明 / 目标ID 不能为空";
        }
        if (parsePositiveInt(amountField.getValue(), -1) <= 0) {
            return "目标数量必须大于 0";
        }
        if (!reputationField.getValue().isBlank()
                && parseNonNegativeInt(reputationField.getValue(), -1) < 0) {
            return "声望必须为空或非负整数";
        }
        for (int index = 0; index < tasksFor(period).size(); index++) {
            if (!creatingTask && index == selectedIndex) {
                continue;
            }
            if (tasksFor(period).get(index).id().equals(idField.getValue().trim())) {
                return "任务ID 已存在：" + idField.getValue().trim();
            }
        }
        return "";
    }

    private void sendSave() {
        if (!snapshot.editable()) {
            statusMessage = tr("screen.daily_bounty.editor.cannot_save_schema");
            return;
        }
        if (ClientPlayNetworking.canSend(BountyEditorNetworking.SavePayload.ID)) {
            ClientPlayNetworking.send(
                    new BountyEditorNetworking.SavePayload(
                            List.copyOf(dailyTasks),
                            List.copyOf(weeklyTasks),
                            List.copyOf(rootRewardPools),
                            List.copyOf(profileRewardPools),
                            snapshot.rewardProfile()));
        }
    }

    private void sendRefresh() {
        if (ClientPlayNetworking.canSend(BountyEditorNetworking.RefreshPayload.ID)) {
            ClientPlayNetworking.send(new BountyEditorNetworking.RefreshPayload());
        }
    }

    private void setupRewardPoolFields(BountyEditorSnapshot.RewardPoolEntry pool) {
        clearRewardPoolFieldWidgets();
        poolIdField = createStandaloneField(
                tr("screen.daily_bounty.editor.reward_pool_id"),
                pool.name(), creatingRewardPool);
        editingRewards.clear();
        editingRewards.addAll(pool.rewards() == null ? List.of() : pool.rewards());
        rewardItemField = createStandaloneField(
                tr("screen.daily_bounty.editor.reward_item_id"),
                "minecraft:diamond", true);
        rewardAmountField = createStandaloneField(
                tr("screen.daily_bounty.editor.reward_amount"),
                "1", true);
        xpAmountField = createStandaloneField(
                tr("screen.daily_bounty.editor.xp_amount"),
                "50", true);
        updateRewardPoolFieldLayout();
    }

    private void clearRewardPoolFieldWidgets() {
        if (poolIdField != null) {
            poolIdField.setFocused(false);
        }
        if (rewardItemField != null) {
            rewardItemField.setFocused(false);
        }
        if (rewardAmountField != null) {
            rewardAmountField.setFocused(false);
        }
        if (xpAmountField != null) {
            xpAmountField.setFocused(false);
        }
        if (itemSearchField != null) {
            itemSearchField.setFocused(false);
        }
        if (focusedField == poolIdField || focusedField == rewardItemField
                || focusedField == rewardAmountField || focusedField == xpAmountField
                || focusedField == itemSearchField) {
            focusedField = null;
        }
        poolIdField = null;
        rewardItemField = null;
        rewardAmountField = null;
        xpAmountField = null;
        itemSearchField = null;
        editingRewards.clear();
        editingXpRewardIndex = -1;
    }

    private EditBox createStandaloneField(
            String label, String value, boolean editable) {
        EditBox field = new EditBox(
                font, 0, 0, 80, FIELD_HEIGHT, Component.literal(label));
        field.setValue(value == null ? "" : value);
        field.setEditable(editable);
        field.setMaxLength(4096);
        return field;
    }

    private void updateRewardPoolFieldLayout() {
        if (poolIdField == null) {
            return;
        }
        int x = contentLeft();
        int y = rewardEditViewportTop();
        int w = contentWidth() - scrollbarReserve();
        int sourceOffset = creatingRewardPool ? 23 : 0;
        poolIdField.setX(x);
        poolIdField.setY(y + rewardPoolIdLogicalY() - rewardEditScrollOffset);
        poolIdField.setWidth(w);
        int itemWidth = Math.max(40, w - SELECT_BUTTON_WIDTH - SELECT_BUTTON_GAP - 76);
        rewardItemField.setX(x);
        rewardItemField.setY(y + rewardItemLogicalY(sourceOffset) - rewardEditScrollOffset);
        rewardItemField.setWidth(itemWidth);
        rewardAmountField.setX(x + itemWidth + SELECT_BUTTON_WIDTH
                + SELECT_BUTTON_GAP * 2);
        rewardAmountField.setY(y + rewardItemLogicalY(sourceOffset) - rewardEditScrollOffset);
        rewardAmountField.setWidth(Math.max(50,
                w - itemWidth - SELECT_BUTTON_WIDTH - SELECT_BUTTON_GAP * 2));
        xpAmountField.setX(x);
        xpAmountField.setY(rewardItemField.getY() + 33);
        xpAmountField.setWidth(Math.min(90, w));
    }

    private int rewardPoolIdLogicalY() {
        return 11;
    }

    private int rewardItemLogicalY(int sourceOffset) {
        return 44 + sourceOffset;
    }

    private int rewardActionLogicalY() {
        int sourceOffset = creatingRewardPool ? 23 : 0;
        return rewardItemLogicalY(sourceOffset) + 33 + FIELD_HEIGHT + 6;
    }

    private int rewardListLogicalTop() {
        return rewardActionLogicalY() + 24;
    }

    private int rewardPoolEditContentHeight() {
        int rows = Math.max(1, editingRewards.size());
        return rewardListLogicalTop() + rows * REWARD_ROW_HEIGHT + 16;
    }

    private void ensureRewardPoolFields() {
        if (poolIdField == null) {
            setupRewardPoolFields(currentEditableRewardPool());
        }
    }

    private BountyEditorSnapshot.RewardPoolEntry currentEditableRewardPool() {
        if (!creatingRewardPool && editingRewardPoolIndex >= 0
                && editingRewardPoolIndex < rewardPoolsForSource(editingRewardPoolSource).size()) {
            return rewardPoolsForSource(editingRewardPoolSource).get(editingRewardPoolIndex);
        }
        return new BountyEditorSnapshot.RewardPoolEntry(
                uniqueRewardPoolId(), List.of(), newRewardPoolSource.key(), true);
    }

    private void ensureItemSearchField() {
        if (itemSearchField != null) {
            itemSearchField.setX(contentLeft());
            itemSearchField.setY(contentTop() + 24);
            itemSearchField.setWidth(contentWidth() - scrollbarReserve());
            return;
        }
        itemSearchField = createStandaloneField(
                tr("screen.daily_bounty.editor.search"), "", true);
        itemSearchField.setX(contentLeft());
        itemSearchField.setY(contentTop() + 24);
        itemSearchField.setWidth(contentWidth() - scrollbarReserve());
    }

    private void ensureTargetSearchField() {
        int extra = targetSelectorMode == TargetSelectorMode.CROP
                || targetSelectorMode == TargetSelectorMode.FISHING
                || targetSelectorMode == TargetSelectorMode.TRADE ? 50 : 36;
        if (targetSearchField != null) {
            targetSearchField.setX(contentLeft());
            targetSearchField.setY(contentTop() + extra);
            targetSearchField.setWidth(contentWidth() - scrollbarReserve());
            return;
        }
        targetSearchField = createStandaloneField(
                tr("screen.daily_bounty.editor.search_target"), "", true);
        targetSearchField.setX(contentLeft());
        targetSearchField.setY(contentTop() + extra);
        targetSearchField.setWidth(contentWidth() - scrollbarReserve());
    }

    private void addItemReward() {
        String item = rewardItemField == null ? "" : rewardItemField.getValue().trim();
        Identifier itemId = Identifier.tryParse(item);
        if (itemId == null || !BuiltInRegistries.ITEM.containsKey(itemId)) {
            statusMessage = tr("screen.daily_bounty.editor.invalid_item") + "：" + item;
            return;
        }
        int count = parsePositiveInt(
                rewardAmountField == null ? "" : rewardAmountField.getValue(), -1);
        if (count <= 0) {
            statusMessage = tr("screen.daily_bounty.editor.invalid_reward_amount");
            return;
        }
        editingRewards.add(new BountyEditorSnapshot.RewardEntry(
                "item", itemId.toString(), count, 0));
        statusMessage = "";
        clampRewardEditScroll();
    }

    private void addXpReward() {
        int amount = parsePositiveInt(
                xpAmountField == null ? "" : xpAmountField.getValue(), -1);
        if (amount <= 0) {
            statusMessage = tr("screen.daily_bounty.editor.invalid_reward_amount");
            return;
        }
        BountyEditorSnapshot.RewardEntry entry =
                new BountyEditorSnapshot.RewardEntry("xp", "", 0, amount);
        if (editingXpRewardIndex >= 0 && editingXpRewardIndex < editingRewards.size()
                && "xp".equalsIgnoreCase(editingRewards.get(editingXpRewardIndex).type())) {
            editingRewards.set(editingXpRewardIndex, entry);
            editingXpRewardIndex = -1;
        } else {
            editingRewards.add(entry);
        }
        statusMessage = "";
        clampRewardEditScroll();
    }

    private void editXpReward(int index) {
        if (index < 0 || index >= editingRewards.size()) {
            return;
        }
        BountyEditorSnapshot.RewardEntry reward = editingRewards.get(index);
        if (!"xp".equalsIgnoreCase(reward.type())) {
            return;
        }
        editingXpRewardIndex = index;
        if (xpAmountField != null) {
            xpAmountField.setValue(Integer.toString(Math.max(1, reward.amount())));
            setFocusedField(xpAmountField);
        }
    }

    private void removeEditingReward(int index) {
        if (index >= 0 && index < editingRewards.size()) {
            editingRewards.remove(index);
            if (editingXpRewardIndex == index) {
                editingXpRewardIndex = -1;
            } else if (editingXpRewardIndex > index) {
                editingXpRewardIndex--;
            }
            clampRewardEditScroll();
        }
    }

    private void saveRewardPoolDraft() {
        String id = poolIdField == null ? "" : poolIdField.getValue().trim();
        if (id.isBlank() || !id.matches("[a-z0-9_\\-.]+")) {
            statusMessage = tr("screen.daily_bounty.editor.invalid_reward_pool_id");
            return;
        }
        PoolSource targetSource = creatingRewardPool ? newRewardPoolSource : editingRewardPoolSource;
        List<BountyEditorSnapshot.RewardPoolEntry> targetPools =
                rewardPoolsForSource(targetSource);
        for (int index = 0; index < targetPools.size(); index++) {
            if (!creatingRewardPool && targetSource == editingRewardPoolSource
                    && index == editingRewardPoolIndex) {
                continue;
            }
            if (targetPools.get(index).name().equals(id)) {
                statusMessage = tr("screen.daily_bounty.editor.reward_pool_duplicate")
                        + "：" + id;
                return;
            }
        }
        if (editingRewards.isEmpty()) {
            statusMessage = tr("screen.daily_bounty.editor.empty_rewards");
            return;
        }
        BountyEditorSnapshot.RewardPoolEntry entry =
                new BountyEditorSnapshot.RewardPoolEntry(
                        id, List.copyOf(editingRewards), targetSource.key(), true);
        if (creatingRewardPool) {
            targetPools.add(entry);
        } else if (editingRewardPoolIndex >= 0
                && editingRewardPoolIndex < targetPools.size()) {
            targetPools.set(editingRewardPoolIndex, entry);
        } else {
            statusMessage = tr("screen.daily_bounty.editor.draft_save_failed")
                    + "：" + id;
            return;
        }
        statusMessage = tr("screen.daily_bounty.editor.reward_pool_draft_saved");
        clearRewardPoolEdit();
        page = Page.REWARD_POOL_MANAGE;
    }

    private void openItemSelector() {
        ensureRewardPoolFields();
        clearEditorFocus();
        itemSelectorScrollOffset = 0;
        page = Page.ITEM_SELECT;
        ensureItemSearchField();
        setFocusedField(itemSearchField);
    }

    private void selectItem(String itemId) {
        ensureRewardPoolFields();
        rewardItemField.setValue(itemId);
        returnToRewardPoolEdit();
    }

    private void selectTarget(String targetId) {
        ensureEditFields();
        if (targetField != null) {
            targetField.setValue(targetId);
        }
        returnToEditPage();
    }

    private void clearRewardPoolEdit() {
        if (poolIdField != null) {
            poolIdField.setFocused(false);
        }
        if (rewardItemField != null) {
            rewardItemField.setFocused(false);
        }
        if (rewardAmountField != null) {
            rewardAmountField.setFocused(false);
        }
        if (xpAmountField != null) {
            xpAmountField.setFocused(false);
        }
        if (itemSearchField != null) {
            itemSearchField.setFocused(false);
        }
        if (targetSearchField != null) {
            targetSearchField.setFocused(false);
        }
        if (focusedField == poolIdField || focusedField == rewardItemField
                || focusedField == rewardAmountField || focusedField == xpAmountField
                || focusedField == itemSearchField || focusedField == targetSearchField) {
            focusedField = null;
        }
        poolIdField = null;
        rewardItemField = null;
        rewardAmountField = null;
        xpAmountField = null;
        itemSearchField = null;
        editingRewards.clear();
        editingRewardPoolIndex = -1;
        editingRewardPoolSource = PoolSource.ROOT;
        newRewardPoolSource = PoolSource.ROOT;
        pendingDeleteRewardPoolSource = PoolSource.ROOT;
        editingXpRewardIndex = -1;
        creatingRewardPool = false;
        rewardEditScrollOffset = 0;
        itemSelectorScrollOffset = 0;
    }

    private void ensureEditFields() {
        if (editFields.isEmpty()) {
            setupEditFields(currentEditTask());
        }
    }

    private void setupEditFields(BountyEditorSnapshot.TaskEntry task) {
        clearEditFields();
        idField = createField(tr("screen.daily_bounty.editor.field.id"),
                task.id(), creatingTask);
        titleField = createField(tr("screen.daily_bounty.editor.field.title"),
                task.title(), true);
        descriptionField = createField(
                tr("screen.daily_bounty.editor.field.description"),
                task.description(), true);
        typeField = createField(tr("screen.daily_bounty.editor.field.type"),
                task.type(), true);
        categoryField = createField(
                tr("screen.daily_bounty.editor.field.category"),
                task.category(), true);
        targetField = createField(tr("screen.daily_bounty.editor.field.target"),
                task.target(), true);
        amountField = createField(tr("screen.daily_bounty.editor.field.amount"),
                Integer.toString(task.amount()), true);
        rewardPoolField = createField(
                tr("screen.daily_bounty.editor.field.reward_pool"),
                task.rewardPool(), true);
        reputationField = createField(
                tr("screen.daily_bounty.editor.field.reputation"),
                task.reputation(), true);
        updateEditFieldLayout();
    }

    private EditBox createField(String label, String value, boolean editable) {
        EditBox field = new EditBox(
                font, 0, 0, 80, FIELD_HEIGHT, Component.literal(label));
        field.setValue(value == null ? "" : value);
        field.setEditable(editable);
        field.setMaxLength(4096);
        editFields.add(new EditField(label, field, 0, 0, 80, editable));
        return field;
    }

    private void updateEditFieldLayout() {
        if (editFields.isEmpty()) {
            return;
        }
        int x = contentLeft();
        int w = contentWidth() - scrollbarReserve();
        boolean singleColumn = w < 380;
        int baseTop = editViewportTop() + 12;
        if (singleColumn) {
            int fieldWidth = Math.max(120, w);
            int selectableWidth = selectableFieldWidth(fieldWidth);
            layoutField(idField, x, fieldWidth, baseTop, 0);
            layoutField(titleField, x, fieldWidth, baseTop, 35);
            layoutField(descriptionField, x, fieldWidth, baseTop, 70);
            layoutField(typeField, x, selectableWidth, baseTop, 105);
            layoutField(categoryField, x, selectableWidth, baseTop, 140);
            layoutField(targetField, x, selectableWidth, baseTop, 175);
            layoutField(amountField, x, Math.min(90, fieldWidth), baseTop, 210);
            layoutField(rewardPoolField, x, selectableWidth, baseTop, 245);
            layoutField(reputationField, x, Math.min(110, fieldWidth), baseTop, 280);
            formContentHeight = formContentHeightForLastField(280);
        } else {
            int gap = 10;
            int idWidth = 145;
            int titleWidth = Math.max(120, w - idWidth - gap);
            int small = Math.max(90, (w - gap * 2) / 3);
            int targetWidth = w - small * 2 - gap * 2;
            int amountWidth = 74;
            int reputationWidth = 92;
            int rewardWidth = Math.max(120, w - amountWidth - reputationWidth - gap * 2);
            layoutField(idField, x, idWidth, baseTop, 0);
            layoutField(titleField, x + idWidth + gap, titleWidth, baseTop, 0);
            layoutField(descriptionField, x, w, baseTop, 35);
            layoutField(typeField, x, selectableFieldWidth(small), baseTop, 70);
            layoutField(categoryField, x + small + gap,
                    selectableFieldWidth(small), baseTop, 70);
            layoutField(targetField, x + small * 2 + gap * 2,
                    selectableFieldWidth(targetWidth), baseTop, 70);
            layoutField(amountField, x, amountWidth, baseTop, 105);
            layoutField(rewardPoolField, x + amountWidth + gap,
                    selectableFieldWidth(rewardWidth), baseTop, 105);
            layoutField(reputationField, x + amountWidth + rewardWidth + gap * 2,
                    reputationWidth, baseTop, 105);
            formContentHeight = formContentHeightForLastField(105);
        }
    }

    private int selectableFieldWidth(int totalWidth) {
        return Math.max(40, totalWidth - SELECT_BUTTON_WIDTH - SELECT_BUTTON_GAP);
    }

    private void layoutField(
            EditBox field, int x, int fieldWidth, int baseTop, int logicalY) {
        field.setX(x);
        field.setY(baseTop + logicalY - formScrollOffset + FIELD_INPUT_OFFSET);
        field.setWidth(Math.max(40, fieldWidth));
        for (int index = 0; index < editFields.size(); index++) {
            EditField editField = editFields.get(index);
            if (editField.field() == field) {
                editFields.set(index, new EditField(
                        editField.label(), field, x, logicalY,
                        Math.max(40, fieldWidth), editField.editable()));
                return;
            }
        }
    }

    private int formContentHeightForLastField(int lastLogicalY) {
        return lastLogicalY + FIELD_INPUT_OFFSET + FIELD_HEIGHT
                + FORM_BOTTOM_PADDING;
    }

    private BountyEditorSnapshot.TaskEntry currentEditTask() {
        if (creatingTask) {
            return defaultTask();
        }
        List<BountyEditorSnapshot.TaskEntry> tasks = tasksFor(period);
        if (tasks.isEmpty()) {
            return defaultTask();
        }
        return tasks.get(Math.max(0, Math.min(selectedIndex, tasks.size() - 1)));
    }

    private BountyEditorSnapshot.TaskEntry defaultTask() {
        String prefix = period == Period.DAILY ? "daily_new_task" : "weekly_new_task";
        return new BountyEditorSnapshot.TaskEntry(
                uniqueId(prefix),
                "新悬赏任务",
                "填写任务说明",
                "kill_entity",
                "combat",
                "minecraft:zombie",
                1,
                effectiveRewardPoolEntries().isEmpty()
                        ? "" : effectiveRewardPoolEntries().get(0).name(),
                "",
                List.of());
    }

    private String uniqueId(String prefix) {
        String id = prefix;
        int suffix = 1;
        while (containsId(id)) {
            id = prefix + "_" + suffix++;
        }
        return id;
    }

    private boolean containsId(String id) {
        return dailyTasks.stream().anyMatch(task -> task.id().equals(id))
                || weeklyTasks.stream().anyMatch(task -> task.id().equals(id));
    }

    private List<BountyEditorSnapshot.RewardEntry> currentDirectRewards() {
        if (creatingTask || selectedIndex < 0 || selectedIndex >= tasksFor(period).size()) {
            return List.of();
        }
        return tasksFor(period).get(selectedIndex).directRewards();
    }

    private void clearEditFields() {
        clearEditorFocus();
        editFields.clear();
        idField = null;
        titleField = null;
        descriptionField = null;
        typeField = null;
        categoryField = null;
        targetField = null;
        amountField = null;
        rewardPoolField = null;
        reputationField = null;
        targetSearchField = null;
        formScrollOffset = 0;
    }

    private void setFocusedField(EditBox field) {
        for (EditField editField : editFields) {
            editField.field().setFocused(editField.field() == field);
        }
        if (poolIdField != null) {
            poolIdField.setFocused(poolIdField == field);
        }
        if (rewardItemField != null) {
            rewardItemField.setFocused(rewardItemField == field);
        }
        if (rewardAmountField != null) {
            rewardAmountField.setFocused(rewardAmountField == field);
        }
        if (xpAmountField != null) {
            xpAmountField.setFocused(xpAmountField == field);
        }
        if (itemSearchField != null) {
            itemSearchField.setFocused(itemSearchField == field);
        }
        if (targetSearchField != null) {
            targetSearchField.setFocused(targetSearchField == field);
        }
        if (field != null) {
            field.setFocused(true);
        }
        focusedField = field;
    }

    private void clearEditorFocus() {
        if (focusedField != null) {
            focusedField.setFocused(false);
        }
        for (EditField editField : editFields) {
            editField.field().setFocused(false);
        }
        if (poolIdField != null) {
            poolIdField.setFocused(false);
        }
        if (rewardItemField != null) {
            rewardItemField.setFocused(false);
        }
        if (rewardAmountField != null) {
            rewardAmountField.setFocused(false);
        }
        if (xpAmountField != null) {
            xpAmountField.setFocused(false);
        }
        if (itemSearchField != null) {
            itemSearchField.setFocused(false);
        }
        if (targetSearchField != null) {
            targetSearchField.setFocused(false);
        }
        focusedField = null;
    }

    private void focusNextField() {
        ensureEditFields();
        int start = focusedField == null ? -1 : indexOf(focusedField);
        for (int step = 1; step <= editFields.size(); step++) {
            EditField editField = editFields.get((start + step) % editFields.size());
            EditBox field = editField.field();
            if (editField.editable()) {
                setFocusedField(field);
                scrollFieldIntoView(field);
                return;
            }
        }
    }

    private int indexOf(EditBox field) {
        for (int index = 0; index < editFields.size(); index++) {
            if (editFields.get(index).field() == field) {
                return index;
            }
        }
        return -1;
    }

    private void scrollFieldIntoView(EditBox field) {
        int viewportTop = editViewportTop();
        int viewportBottom = editViewportBottom();
        if (field.getY() < viewportTop) {
            formScrollOffset = Math.max(0, formScrollOffset - (viewportTop - field.getY()) - 12);
        } else if (field.getY() + FIELD_HEIGHT > viewportBottom) {
            int maxScroll = Math.max(0, formContentHeight - Math.max(1, viewportBottom - viewportTop));
            formScrollOffset = Math.min(maxScroll,
                    formScrollOffset + field.getY() + FIELD_HEIGHT - viewportBottom + 12);
        }
        updateEditFieldLayout();
    }

    private List<SelectorOption> typeOptions() {
        return List.of(
                new SelectorOption("kill_entity",
                        tr("screen.daily_bounty.editor.type.kill_entity"), ""),
                new SelectorOption("mine_block",
                        tr("screen.daily_bounty.editor.type.mine_block"), ""),
                new SelectorOption("harvest_crop",
                        tr("screen.daily_bounty.editor.type.harvest_crop"), ""),
                new SelectorOption("submit_item",
                        tr("screen.daily_bounty.editor.type.submit_item"), ""),
                new SelectorOption("fishing",
                        tr("screen.daily_bounty.editor.type.fishing"), ""),
                new SelectorOption("explore_biome",
                        tr("screen.daily_bounty.editor.type.explore_biome"), ""),
                new SelectorOption("villager_trade",
                        tr("screen.daily_bounty.editor.type.villager_trade"), ""));
    }

    private List<SelectorOption> categoryOptions() {
        return List.of(
                new SelectorOption("combat",
                        tr("screen.daily_bounty.editor.category.combat"), ""),
                new SelectorOption("mining",
                        tr("screen.daily_bounty.editor.category.mining"), ""),
                new SelectorOption("farming",
                        tr("screen.daily_bounty.editor.category.farming"), ""),
                new SelectorOption("fishing",
                        tr("screen.daily_bounty.editor.category.fishing"), ""),
                new SelectorOption("exploration",
                        tr("screen.daily_bounty.editor.category.exploration"), ""),
                new SelectorOption("submit",
                        tr("screen.daily_bounty.editor.category.submit"), ""),
                new SelectorOption("trade",
                        tr("screen.daily_bounty.editor.category.trade"), ""),
                new SelectorOption("challenge",
                        tr("screen.daily_bounty.editor.category.challenge"), ""),
                new SelectorOption("long_term",
                        tr("screen.daily_bounty.editor.category.long_term"), ""),
                new SelectorOption("flex",
                        tr("screen.daily_bounty.editor.category.flex"), ""));
    }

    private List<SelectorOption> rewardPoolOptions() {
        List<SelectorOption> options = new ArrayList<>();
        for (BountyEditorSnapshot.RewardPoolEntry entry : effectiveRewardPoolEntries()) {
            options.add(new SelectorOption(entry.name(), entry.name(),
                    rewardSummary(entry.rewards())));
        }
        return options;
    }

    private List<BountyEditorSnapshot.RewardPoolEntry> effectiveRewardPoolEntries() {
        List<BountyEditorSnapshot.RewardPoolEntry> entries = new ArrayList<>();
        for (BountyEditorSnapshot.RewardPoolEntry entry : rootRewardPools) {
            entries.add(entry);
        }
        for (BountyEditorSnapshot.RewardPoolEntry entry : profileRewardPools) {
            int existing = findRewardPoolEntry(entries, entry.name());
            if (existing >= 0) {
                entries.set(existing, entry);
            } else {
                entries.add(entry);
            }
        }
        entries.sort(Comparator.comparing(BountyEditorSnapshot.RewardPoolEntry::name));
        return entries;
    }

    private int findRewardPoolEntry(
            List<BountyEditorSnapshot.RewardPoolEntry> entries, String name) {
        for (int index = 0; index < entries.size(); index++) {
            if (entries.get(index).name().equals(name)) {
                return index;
            }
        }
        return -1;
    }

    private List<ManagedRewardPool> managedRewardPools() {
        List<ManagedRewardPool> pools = new ArrayList<>();
        for (int index = 0; index < profileRewardPools.size(); index++) {
            pools.add(new ManagedRewardPool(
                    profileRewardPools.get(index), index, PoolSource.PROFILE));
        }
        for (int index = 0; index < rootRewardPools.size(); index++) {
            pools.add(new ManagedRewardPool(rootRewardPools.get(index), index, PoolSource.ROOT));
        }
        pools.sort(Comparator.comparing(pool -> pool.entry().name()
                + (pool.source() == PoolSource.PROFILE ? ":0" : ":1")));
        return pools;
    }

    private List<ItemOption> itemOptions() {
        String query = itemSearchField == null
                ? "" : itemSearchField.getValue().trim().toLowerCase(Locale.ROOT);
        List<ItemOption> options = new ArrayList<>();
        for (BountyEditorSnapshot.TargetChoice choice : snapshot.itemChoices()) {
            String searchable = searchable(choice);
            if (query.isBlank() || searchable.contains(query)) {
                options.add(new ItemOption(choice.id(), choice.displayName()));
            }
        }
        options.sort(Comparator.comparing(ItemOption::id));
        return options;
    }

    private List<TargetOption> targetOptions() {
        String query = targetSearchField == null
                ? "" : targetSearchField.getValue().trim().toLowerCase(Locale.ROOT);
        List<TargetOption> options = new ArrayList<>(switch (targetSelectorMode) {
            case ENTITY -> optionsFromChoices(snapshot.entityChoices(), query, "");
            case BLOCK -> optionsFromChoices(snapshot.blockChoices(), query, "");
            case ITEM -> optionsFromChoices(snapshot.itemChoices(), query, "");
            case BIOME -> optionsFromChoices(snapshot.biomeChoices(), query, "");
            case CROP -> cropSelectorAllBlocks
                    ? optionsFromChoices(snapshot.blockChoices(), query,
                    "  " + tr("screen.daily_bounty.editor.crop_unstable_warning"))
                    : stableCropOptions(query);
            case FISHING -> fixedTargetOptions(query, List.of(
                    new TargetOption("#minecraft:fishes",
                            tr("screen.daily_bounty.editor.fishing_fishes"),
                            "minecraft", "")));
            case TRADE -> fixedTargetOptions(query, List.of(
                    new TargetOption("any",
                            tr("screen.daily_bounty.editor.trade_any"),
                            "daily_bounty", "")));
        });
        options.sort(Comparator.comparing(TargetOption::id));
        return options;
    }

    private List<TargetOption> optionsFromChoices(
            List<BountyEditorSnapshot.TargetChoice> choices,
            String query,
            String warning) {
        List<TargetOption> options = new ArrayList<>();
        for (BountyEditorSnapshot.TargetChoice choice : choices) {
            if (query.isBlank() || searchable(choice).contains(query)) {
                options.add(new TargetOption(choice.id(), choice.displayName(),
                        choice.namespace(), warning));
            }
        }
        return options;
    }

    private List<TargetOption> stableCropOptions(String query) {
        List<TargetOption> options = new ArrayList<>();
        for (String id : STABLE_CROP_TARGETS) {
            BountyEditorSnapshot.TargetChoice choice = choiceById(snapshot.blockChoices(), id);
            String display = choice == null ? fallbackItemName(id) : choice.displayName();
            String namespace = choice == null ? namespaceOf(id) : choice.namespace();
            BountyEditorSnapshot.TargetChoice searchableChoice =
                    new BountyEditorSnapshot.TargetChoice(id, display, namespace);
            if (query.isBlank() || searchable(searchableChoice).contains(query)) {
                options.add(new TargetOption(id, display, namespace, ""));
            }
        }
        return options;
    }

    private List<TargetOption> fixedTargetOptions(
            String query, List<TargetOption> choices) {
        if (query.isBlank()) {
            return choices;
        }
        return choices.stream()
                .filter(option -> (option.id() + " " + option.displayName()
                        + " " + option.namespace()).toLowerCase(Locale.ROOT).contains(query))
                .toList();
    }

    private BountyEditorSnapshot.TargetChoice choiceById(
            List<BountyEditorSnapshot.TargetChoice> choices, String id) {
        for (BountyEditorSnapshot.TargetChoice choice : choices) {
            if (choice.id().equals(id)) {
                return choice;
            }
        }
        return null;
    }

    private String searchable(BountyEditorSnapshot.TargetChoice choice) {
        return (choice.id() + " " + choice.displayName()
                + " " + choice.namespace()).toLowerCase(Locale.ROOT);
    }

    private String namespaceOf(String id) {
        int colon = id.indexOf(':');
        return colon > 0 ? id.substring(0, colon) : "";
    }

    private int findRootRewardPool(String name) {
        for (int index = 0; index < rootRewardPools.size(); index++) {
            if (rootRewardPools.get(index).name().equals(name)) {
                return index;
            }
        }
        return -1;
    }

    private int findProfileRewardPool(String name) {
        for (int index = 0; index < profileRewardPools.size(); index++) {
            if (profileRewardPools.get(index).name().equals(name)) {
                return index;
            }
        }
        return -1;
    }

    private List<BountyEditorSnapshot.RewardPoolEntry> rewardPoolsForSource(
            PoolSource source) {
        return source == PoolSource.PROFILE ? profileRewardPools : rootRewardPools;
    }

    private Set<String> referencedRewardPools() {
        Set<String> referenced = new java.util.HashSet<>();
        collectReferencedRewardPools(dailyTasks, referenced);
        collectReferencedRewardPools(weeklyTasks, referenced);
        return referenced;
    }

    private void collectReferencedRewardPools(
            List<BountyEditorSnapshot.TaskEntry> tasks, Set<String> referenced) {
        for (BountyEditorSnapshot.TaskEntry task : tasks) {
            if (task.directRewards() == null || task.directRewards().isEmpty()) {
                String pool = task.rewardPool();
                if (pool != null && !pool.isBlank()) {
                    referenced.add(pool);
                }
            }
        }
    }

    private int referencedCount(List<BountyEditorSnapshot.RewardPoolEntry> pools) {
        Set<String> referenced = referencedRewardPools();
        int count = 0;
        for (BountyEditorSnapshot.RewardPoolEntry pool : pools) {
            if (referenced.contains(pool.name())) {
                count++;
            }
        }
        return count;
    }

    private String referenceWarning(String poolName, PoolSource source) {
        if (!referencedRewardPools().contains(poolName)) {
            return tr("screen.daily_bounty.editor.pool_not_referenced");
        }
        if (source == PoolSource.PROFILE && findRootRewardPool(poolName) >= 0) {
            return tr("screen.daily_bounty.editor.pool_delete_profile_fallback");
        }
        return tr("screen.daily_bounty.editor.pool_delete_missing_warning");
    }

    private BulkDeleteSummary bulkDeleteSummary(BulkDeleteAction action) {
        Set<String> referenced = referencedRewardPools();
        List<BountyEditorSnapshot.RewardPoolEntry> targets = switch (action) {
            case DELETE_UNUSED -> editablePools().stream()
                    .filter(pool -> !referenced.contains(pool.name()))
                    .toList();
            case CLEAR_ROOT -> List.copyOf(rootRewardPools);
            case CLEAR_PROFILE -> List.copyOf(profileRewardPools);
        };
        int referencedCount = 0;
        for (BountyEditorSnapshot.RewardPoolEntry pool : targets) {
            if (referenced.contains(pool.name())) {
                referencedCount++;
            }
        }
        String preview = targets.stream()
                .limit(8)
                .map(BountyEditorSnapshot.RewardPoolEntry::name)
                .reduce((left, right) -> left + ", " + right)
                .orElse(tr("screen.daily_bounty.editor.none"));
        String title = switch (action) {
            case DELETE_UNUSED -> tr("screen.daily_bounty.editor.delete_unused_summary");
            case CLEAR_ROOT -> tr("screen.daily_bounty.editor.clear_root_summary");
            case CLEAR_PROFILE -> tr("screen.daily_bounty.editor.clear_profile_summary")
                    + "：" + snapshot.rewardProfile();
        };
        return new BulkDeleteSummary(title, targets.size(), referencedCount, preview);
    }

    private List<BountyEditorSnapshot.RewardPoolEntry> editablePools() {
        List<BountyEditorSnapshot.RewardPoolEntry> pools = new ArrayList<>();
        pools.addAll(rootRewardPools);
        pools.addAll(profileRewardPools);
        return pools;
    }

    private String uniqueRewardPoolId() {
        String prefix = "custom_reward_pool";
        String id = prefix;
        int suffix = 1;
        while (rewardPoolExists(id) || findRootRewardPool(id) >= 0) {
            id = prefix + "_" + suffix++;
        }
        return id;
    }

    private String rewardSummary(List<BountyEditorSnapshot.RewardEntry> rewards) {
        if (rewards == null || rewards.isEmpty()) {
            return tr("screen.daily_bounty.editor.none");
        }
        List<String> parts = new ArrayList<>();
        for (BountyEditorSnapshot.RewardEntry reward : rewards) {
            parts.add(rewardText(reward));
        }
        return String.join("，", parts);
    }

    private String rewardText(BountyEditorSnapshot.RewardEntry reward) {
        if (reward == null) {
            return "";
        }
        if ("xp".equalsIgnoreCase(reward.type())) {
            return tr("screen.daily_bounty.editor.reward.xp")
                    + " ×" + Math.max(0, reward.amount());
        }
        String item = formatItemName(reward.item());
        return item + " ×" + Math.max(0, reward.count());
    }

    private String formatItemName(String itemId) {
        String safe = itemId == null ? "" : itemId.trim();
        return switch (safe) {
            case "minecraft:arrow" -> tr("screen.daily_bounty.editor.item.arrow");
            case "minecraft:iron_ingot" -> tr("screen.daily_bounty.editor.item.iron_ingot");
            case "minecraft:gold_ingot" -> tr("screen.daily_bounty.editor.item.gold_ingot");
            case "minecraft:emerald" -> tr("screen.daily_bounty.editor.item.emerald");
            case "minecraft:diamond" -> tr("screen.daily_bounty.editor.item.diamond");
            case "minecraft:redstone" -> tr("screen.daily_bounty.editor.item.redstone");
            case "minecraft:lapis_lazuli" -> tr("screen.daily_bounty.editor.item.lapis_lazuli");
            case "minecraft:coal" -> tr("screen.daily_bounty.editor.item.coal");
            case "minecraft:torch" -> tr("screen.daily_bounty.editor.item.torch");
            case "minecraft:bread" -> tr("screen.daily_bounty.editor.item.bread");
            case "minecraft:cooked_beef" -> tr("screen.daily_bounty.editor.item.cooked_beef");
            case "minecraft:golden_carrot" -> tr("screen.daily_bounty.editor.item.golden_carrot");
            case "minecraft:bone_meal" -> tr("screen.daily_bounty.editor.item.bone_meal");
            default -> fallbackItemName(safe);
        };
    }

    private String fallbackItemName(String itemId) {
        if (itemId == null || itemId.isBlank()) {
            return tr("screen.daily_bounty.editor.unknown");
        }
        if (itemId.startsWith("minecraft:")) {
            return itemId.substring("minecraft:".length());
        }
        int colon = itemId.indexOf(':');
        return colon >= 0 && colon + 1 < itemId.length()
                ? itemId.substring(colon + 1) : itemId;
    }

    private boolean rewardPoolExists(String poolName) {
        if (poolName == null || poolName.isBlank()) {
            return true;
        }
        for (BountyEditorSnapshot.RewardPoolEntry entry : effectiveRewardPoolEntries()) {
            if (entry.name().equals(poolName)) {
                return true;
            }
        }
        return false;
    }

    private List<BountyEditorSnapshot.TaskEntry> tasksFor(Period period) {
        return period == Period.DAILY ? dailyTasks : weeklyTasks;
    }

    private int getScroll(Period period) {
        return period == Period.DAILY ? dailyScrollOffset : weeklyScrollOffset;
    }

    private void setScroll(Period period, int offset) {
        if (period == Period.DAILY) {
            dailyScrollOffset = offset;
        } else {
            weeklyScrollOffset = offset;
        }
    }

    private void clampScrollOffsets() {
        int listHeight = viewportHeightFrom(listViewportTop());
        dailyScrollOffset = Math.max(0, Math.min(dailyScrollOffset,
                Math.max(0, dailyTasks.size() * ROW_HEIGHT - listHeight)));
        weeklyScrollOffset = Math.max(0, Math.min(weeklyScrollOffset,
                Math.max(0, weeklyTasks.size() * ROW_HEIGHT - listHeight)));
    }

    private int panelWidth() {
        int available = Math.max(1, width - MARGIN * 2);
        return Math.max(Math.min(MIN_PANEL_WIDTH, available),
                Math.min(MAX_PANEL_WIDTH, available));
    }

    private int panelHeight() {
        int available = Math.max(1, height - MARGIN * 2);
        return Math.max(Math.min(MIN_PANEL_HEIGHT, available),
                Math.min(MAX_PANEL_HEIGHT, available));
    }

    private int panelLeft() {
        return Math.max(MARGIN, (width - panelWidth()) / 2);
    }

    private int panelTop() {
        return Math.max(MARGIN, (height - panelHeight()) / 2);
    }

    private int contentLeft() {
        return panelLeft() + 14;
    }

    private int contentTop() {
        return panelTop() + TOP_BAR_HEIGHT;
    }

    private int contentWidth() {
        return Math.max(80, panelWidth() - 28);
    }

    private int bottomBarTop() {
        return panelTop() + panelHeight() - BOTTOM_BAR_HEIGHT;
    }

    private int contentBottom() {
        return Math.max(contentTop() + 1, bottomBarTop() - CONTENT_GAP);
    }

    private int viewportHeightFrom(int top) {
        return Math.max(0, contentBottom() - top);
    }

    private boolean isRectVisible(int y, int height, int viewportTop, int viewportBottom) {
        return y + height >= viewportTop && y < viewportBottom;
    }

    private int bottomButtonY() {
        return bottomBarTop() + Math.max(4, (BOTTOM_BAR_HEIGHT - BUTTON_HEIGHT) / 2);
    }

    private int listViewportTop() {
        return contentTop() + 22;
    }

    private int editViewportTop() {
        return contentTop() + 22;
    }

    private int editViewportBottom() {
        return Math.max(editViewportTop() + 1, contentBottom());
    }

    private int selectorViewportTop() {
        return contentTop() + 30;
    }

    private int selectorViewportBottom() {
        return Math.max(selectorViewportTop() + 1, contentBottom());
    }

    private int rewardPoolViewportTop() {
        return contentTop() + 42;
    }

    private int rewardEditViewportTop() {
        return contentTop() + 22;
    }

    private int itemSelectorViewportTop() {
        return contentTop() + 50;
    }

    private int scrollbarReserve() {
        return 7;
    }

    private boolean isMouseInListViewport(double mouseX, double mouseY) {
        int x = contentLeft();
        int y = listViewportTop();
        int h = viewportHeightFrom(y);
        return mouseX >= x && mouseX < x + contentWidth()
                && mouseY >= y && mouseY < y + h;
    }

    private boolean isMouseInEditViewport(double mouseX, double mouseY) {
        return mouseX >= contentLeft() && mouseX < contentLeft() + contentWidth()
                && mouseY >= editViewportTop() && mouseY < editViewportBottom();
    }

    private boolean isMouseInSelectorViewport(double mouseX, double mouseY) {
        return mouseX >= contentLeft() && mouseX < contentLeft() + contentWidth()
                && mouseY >= selectorViewportTop() && mouseY < selectorViewportBottom();
    }

    private boolean isMouseInRewardPoolViewport(double mouseX, double mouseY) {
        int top = rewardPoolViewportTop();
        int bottom = contentBottom();
        return mouseX >= contentLeft() && mouseX < contentLeft() + contentWidth()
                && mouseY >= top && mouseY < bottom;
    }

    private boolean isMouseInRewardEditViewport(double mouseX, double mouseY) {
        int top = rewardEditViewportTop();
        int bottom = contentBottom();
        return mouseX >= contentLeft() && mouseX < contentLeft() + contentWidth()
                && mouseY >= top && mouseY < bottom;
    }

    private boolean isMouseInItemSelectorViewport(double mouseX, double mouseY) {
        int top = itemSelectorViewportTop();
        int bottom = contentBottom();
        return mouseX >= contentLeft() && mouseX < contentLeft() + contentWidth()
                && mouseY >= top && mouseY < bottom;
    }

    private int maxSelectorScroll() {
        int rowHeight = page == Page.REWARD_POOL_SELECT
                ? REWARD_POOL_ROW_HEIGHT : SELECTOR_ROW_HEIGHT;
        int contentHeight = selectorOptionsForCurrentPage().size() * rowHeight;
        int viewportHeight = Math.max(1, selectorViewportBottom() - selectorViewportTop());
        return Math.max(0, contentHeight - viewportHeight);
    }

    private List<SelectorOption> selectorOptionsForCurrentPage() {
        return switch (page) {
            case TYPE_SELECT -> typeOptions();
            case CATEGORY_SELECT -> categoryOptions();
            case REWARD_POOL_SELECT -> rewardPoolOptions();
            default -> List.of();
        };
    }

    private int maxRewardPoolScroll() {
        int viewportHeight = viewportHeightFrom(rewardPoolViewportTop());
        return Math.max(0, managedRewardPools().size() * POOL_ROW_HEIGHT - viewportHeight);
    }

    private int maxRewardEditScroll() {
        int viewportHeight = viewportHeightFrom(rewardEditViewportTop());
        return Math.max(0, rewardPoolEditContentHeight() - viewportHeight);
    }

    private int maxItemSelectorScroll() {
        int listTop = itemSearchField == null
                ? itemSelectorViewportTop() : itemSearchField.getY() + FIELD_HEIGHT + CONTENT_GAP;
        int viewportHeight = viewportHeightFrom(listTop);
        return Math.max(0, itemOptions().size() * ITEM_ROW_HEIGHT - viewportHeight);
    }

    private int maxTargetSelectorScroll() {
        int listTop = targetSearchField == null
                ? itemSelectorViewportTop() : targetSearchField.getY() + FIELD_HEIGHT + CONTENT_GAP;
        int viewportHeight = viewportHeightFrom(listTop);
        return Math.max(0, targetOptions().size() * TARGET_ROW_HEIGHT - viewportHeight);
    }

    private void clampRewardPoolScroll() {
        rewardPoolScrollOffset = Math.max(0,
                Math.min(rewardPoolScrollOffset, maxRewardPoolScroll()));
    }

    private void clampRewardEditScroll() {
        rewardEditScrollOffset = Math.max(0,
                Math.min(rewardEditScrollOffset, maxRewardEditScroll()));
    }

    private boolean isFieldVisible(EditBox field, int viewportTop, int viewportBottom) {
        return field.getY() + FIELD_HEIGHT >= viewportTop && field.getY() < viewportBottom;
    }

    private int scrollDelta(double verticalAmount) {
        int delta = (int) Math.round(-verticalAmount * SCROLL_STEP);
        if (delta == 0 && verticalAmount != 0.0D) {
            delta = verticalAmount > 0.0D ? -SCROLL_STEP : SCROLL_STEP;
        }
        return delta;
    }

    private void button(
            GuiGraphicsExtractor context,
            int x,
            int y,
            int buttonWidth,
            int buttonHeight,
            String label,
            int color,
            Runnable action) {
        if (buttonWidth <= 0 || buttonHeight <= 0) {
            return;
        }
        boolean hover = isMouseOver(x, y, buttonWidth, buttonHeight);
        context.fill(x, y, x + buttonWidth, y + buttonHeight,
                hover ? 0xAA4B2E15 : 0x88432B18);
        context.fill(x, y + buttonHeight - 1,
                x + buttonWidth, y + buttonHeight, color);
        drawCenteredText(context, clippedText(label, Math.max(1, buttonWidth - 4)),
                x + buttonWidth / 2, y + 5, color);
        clickAreas.add(new ClickArea(x, y, buttonWidth, buttonHeight, label, action));
    }

    private void drawBottomButtonRow(GuiGraphicsExtractor context, ButtonSpec... buttons) {
        int x = contentLeft();
        int y = bottomButtonY();
        int w = contentWidth();
        int totalGap = BUTTON_GAP * Math.max(0, buttons.length - 1);
        int desired = totalGap;
        for (ButtonSpec spec : buttons) {
            desired += spec.width();
        }
        int cursor = x;
        if (desired <= w) {
            for (ButtonSpec spec : buttons) {
                button(context, cursor, y, spec.width(), BUTTON_HEIGHT,
                        spec.label(), spec.color(), spec.action());
                cursor += spec.width() + BUTTON_GAP;
            }
            return;
        }
        int slot = Math.max(1, (w - totalGap) / Math.max(1, buttons.length));
        for (int index = 0; index < buttons.length; index++) {
            ButtonSpec spec = buttons[index];
            int width = index == buttons.length - 1
                    ? Math.max(1, x + w - cursor) : slot;
            button(context, cursor, y, width, BUTTON_HEIGHT,
                    spec.label(), spec.color(), spec.action());
            cursor += width + BUTTON_GAP;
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
        int thumbY = y + (maxScroll <= 0 ? 0 : scrollOffset * travel / maxScroll);
        context.fill(x, thumbY, x + 3, thumbY + thumbHeight, 0xAAFFD36A);
    }

    private boolean isMouseOver(int x, int y, int buttonWidth, int buttonHeight) {
        double mouseX = minecraft == null ? -1 : minecraft.mouseHandler.xpos()
                * this.width / minecraft.getWindow().getScreenWidth();
        double mouseY = minecraft == null ? -1 : minecraft.mouseHandler.ypos()
                * this.height / minecraft.getWindow().getScreenHeight();
        return mouseX >= x && mouseX < x + buttonWidth
                && mouseY >= y && mouseY < y + buttonHeight;
    }

    private void drawHover(GuiGraphicsExtractor context, int mouseX, int mouseY) {
        for (ClickArea area : clickAreas) {
            if (area.contains(mouseX, mouseY)) {
                context.setTooltipForNextFrame(font, Component.literal(area.hover()), mouseX, mouseY);
                return;
            }
        }
    }

    private void drawText(GuiGraphicsExtractor context, String text, int x, int y, int color) {
        context.text(font, text, x, y, color, false);
    }

    private void drawClippedText(
            GuiGraphicsExtractor context, String text, int x, int y, int maxWidth, int color) {
        context.text(font, clippedText(text, maxWidth), x, y, color, false);
    }

    private void drawRightText(GuiGraphicsExtractor context, String text, int rightX, int y, int color) {
        context.text(font, text, rightX - font.width(text), y, color, false);
    }

    private void drawCenteredText(GuiGraphicsExtractor context, String text, int centerX, int y, int color) {
        context.text(font, text, centerX - font.width(text) / 2, y, color, false);
    }

    private String clippedText(String text, int maxWidth) {
        String safe = text == null ? "" : text;
        if (font.width(safe) <= maxWidth) {
            return safe;
        }
        String suffix = "...";
        int end = safe.length();
        while (end > 0
                && font.width(safe.substring(0, end)) + font.width(suffix)
                > maxWidth) {
            end--;
        }
        return safe.substring(0, Math.max(0, end)) + suffix;
    }

    private void drawWrapped(
            GuiGraphicsExtractor context,
            String text,
            int x,
            int y,
            int wrapWidth,
            int color,
            int maxLines) {
        List<FormattedCharSequence> lines = font.split(Component.literal(text), wrapWidth);
        for (int index = 0; index < lines.size() && index < maxLines; index++) {
            context.text(font, lines.get(index), x, y + index * 10, color, false);
        }
    }

    private String tr(String key) {
        return I18n.get(key);
    }

    private String periodName(Period period) {
        return period == Period.DAILY
                ? tr("screen.daily_bounty.editor.daily_pool")
                : tr("screen.daily_bounty.editor.weekly_pool");
    }

    private String rewardPoolEditStatusText() {
        PoolSource source = creatingRewardPool ? newRewardPoolSource : editingRewardPoolSource;
        String id = poolIdField == null ? "" : poolIdField.getValue();
        String status = source == PoolSource.PROFILE || findProfileRewardPool(id) < 0
                ? tr("screen.daily_bounty.editor.pool_effective")
                : tr("screen.daily_bounty.editor.pool_overridden");
        return tr("screen.daily_bounty.editor.reward_pool_source")
                + "：" + sourceName(source)
                + "  " + status;
    }

    private String sourceName(PoolSource source) {
        return source == PoolSource.PROFILE
                ? tr("screen.daily_bounty.editor.reward_pool_source_profile_short")
                + "：" + snapshot.rewardProfile()
                : tr("screen.daily_bounty.editor.reward_pool_source_root_short");
    }

    private String sourceLabel(ManagedRewardPool pool) {
        if (pool.source() == PoolSource.PROFILE) {
            return tr("screen.daily_bounty.editor.reward_pool_source_profile")
                    + "：" + snapshot.rewardProfile()
                    + "，" + tr("screen.daily_bounty.editor.pool_effective");
        }
        if (findProfileRewardPool(pool.entry().name()) >= 0) {
            return tr("screen.daily_bounty.editor.reward_pool_source_root")
                    + "，" + tr("screen.daily_bounty.editor.pool_overridden");
        }
        return tr("screen.daily_bounty.editor.reward_pool_source_root")
                + "，" + tr("screen.daily_bounty.editor.pool_effective");
    }

    private TargetSelectorMode targetSelectorModeForType() {
        if (typeField == null) {
            return null;
        }
        return switch (safeLower(typeField.getValue())) {
            case "kill_entity" -> TargetSelectorMode.ENTITY;
            case "mine_block" -> TargetSelectorMode.BLOCK;
            case "submit_item" -> TargetSelectorMode.ITEM;
            case "explore_biome" -> TargetSelectorMode.BIOME;
            case "harvest_crop" -> TargetSelectorMode.CROP;
            case "fishing" -> TargetSelectorMode.FISHING;
            case "villager_trade" -> TargetSelectorMode.TRADE;
            default -> null;
        };
    }

    private String targetSelectorTitle() {
        return switch (targetSelectorMode) {
            case ENTITY -> tr("screen.daily_bounty.editor.choose_entity_target");
            case BLOCK -> tr("screen.daily_bounty.editor.choose_block_target");
            case ITEM -> tr("screen.daily_bounty.editor.choose_item_target");
            case BIOME -> tr("screen.daily_bounty.editor.choose_biome_target");
            case CROP -> tr("screen.daily_bounty.editor.choose_crop_target");
            case FISHING -> tr("screen.daily_bounty.editor.choose_fishing_target");
            case TRADE -> tr("screen.daily_bounty.editor.choose_trade_target");
        };
    }

    private String targetHint() {
        if (typeField == null) {
            return "";
        }
        return switch (safeLower(typeField.getValue())) {
            case "kill_entity" -> tr("screen.daily_bounty.editor.target_hint.kill_entity");
            case "mine_block" -> tr("screen.daily_bounty.editor.target_hint.mine_block");
            case "submit_item" -> tr("screen.daily_bounty.editor.target_hint.submit_item");
            case "explore_biome" -> tr("screen.daily_bounty.editor.target_hint.explore_biome");
            case "harvest_crop" -> tr("screen.daily_bounty.editor.target_hint.harvest_crop");
            case "fishing" -> tr("screen.daily_bounty.editor.target_hint.fishing");
            case "villager_trade" -> tr("screen.daily_bounty.editor.target_hint.villager_trade");
            default -> tr("screen.daily_bounty.editor.unknown_target_type");
        };
    }

    private String targetWarning() {
        TargetSelectorMode mode = targetSelectorModeForType();
        if (mode == null || targetField == null || targetField.getValue().isBlank()) {
            return "";
        }
        String target = targetField.getValue().trim();
        if (targetExistsForMode(mode, target)) {
            return "";
        }
        if (mode == TargetSelectorMode.CROP && !STABLE_CROP_TARGETS.contains(target)) {
            return tr("screen.daily_bounty.editor.current_target_may_not_match");
        }
        return tr("screen.daily_bounty.editor.target_missing");
    }

    private boolean targetExistsForMode(TargetSelectorMode mode, String target) {
        return switch (mode) {
            case ENTITY -> choiceById(snapshot.entityChoices(), target) != null;
            case BLOCK -> choiceById(snapshot.blockChoices(), target) != null;
            case ITEM -> choiceById(snapshot.itemChoices(), target) != null;
            case BIOME -> choiceById(snapshot.biomeChoices(), target) != null;
            case CROP -> STABLE_CROP_TARGETS.contains(target);
            case FISHING -> "#minecraft:fishes".equals(target) || "any".equals(target);
            case TRADE -> "any".equals(target);
        };
    }

    private String displayTaskType(String rawType) {
        return switch (safeLower(rawType)) {
            case "kill_entity" -> tr("screen.daily_bounty.editor.type.kill_entity");
            case "mine_block" -> tr("screen.daily_bounty.editor.type.mine_block");
            case "harvest_crop" -> tr("screen.daily_bounty.editor.type.harvest_crop");
            case "submit_item" -> tr("screen.daily_bounty.editor.type.submit_item");
            case "fishing" -> tr("screen.daily_bounty.editor.type.fishing");
            case "explore_biome" -> tr("screen.daily_bounty.editor.type.explore_biome");
            case "villager_trade" -> tr("screen.daily_bounty.editor.type.villager_trade");
            default -> rawType == null || rawType.isBlank()
                    ? tr("screen.daily_bounty.editor.unknown_type") : rawType;
        };
    }

    private String displayCategory(String rawCategory) {
        return switch (safeLower(rawCategory)) {
            case "combat" -> tr("screen.daily_bounty.editor.category.combat");
            case "mining" -> tr("screen.daily_bounty.editor.category.mining");
            case "farming" -> tr("screen.daily_bounty.editor.category.farming");
            case "fishing" -> tr("screen.daily_bounty.editor.category.fishing");
            case "exploration" -> tr("screen.daily_bounty.editor.category.exploration");
            case "submit" -> tr("screen.daily_bounty.editor.category.submit");
            case "trade" -> tr("screen.daily_bounty.editor.category.trade");
            case "challenge" -> tr("screen.daily_bounty.editor.category.challenge");
            case "long_term" -> tr("screen.daily_bounty.editor.category.long_term");
            case "flex" -> tr("screen.daily_bounty.editor.category.flex");
            default -> rawCategory == null || rawCategory.isBlank()
                    ? tr("screen.daily_bounty.editor.unknown_category") : rawCategory;
        };
    }

    private String safeLower(String value) {
        return value == null ? "" : value.trim().toLowerCase();
    }

    private boolean isSelectorPage(Page currentPage) {
        return currentPage == Page.TYPE_SELECT
                || currentPage == Page.CATEGORY_SELECT
                || currentPage == Page.REWARD_POOL_SELECT;
    }

    private int parsePositiveInt(String value, int fallback) {
        try {
            return Math.max(1, Integer.parseInt(value.trim()));
        } catch (RuntimeException exception) {
            return fallback;
        }
    }

    private int parseNonNegativeInt(String value, int fallback) {
        try {
            return Math.max(0, Integer.parseInt(value.trim()));
        } catch (RuntimeException exception) {
            return fallback;
        }
    }

    private enum Page {
        HOME,
        LIST,
        EDIT,
        DELETE,
        CLEAR_POOL,
        TYPE_SELECT,
        CATEGORY_SELECT,
        REWARD_POOL_SELECT,
        REWARD_POOL_MANAGE,
        REWARD_POOL_EDIT,
        REWARD_POOL_DELETE,
        REWARD_POOL_BULK_DELETE,
        ITEM_SELECT,
        TARGET_SELECT
    }

    private enum Period {
        DAILY,
        WEEKLY
    }

    private record EditField(
            String label,
            EditBox field,
            int logicalX,
            int logicalY,
            int width,
            boolean editable) {
    }

    private record ClickArea(
            int x, int y, int width, int height, String hover, Runnable action) {
        private boolean contains(double mouseX, double mouseY) {
            return mouseX >= x && mouseX < x + width
                    && mouseY >= y && mouseY < y + height;
        }
    }

    private record SelectorOption(String value, String display, String summary) {
    }

    private enum PoolSource {
        ROOT("root"),
        PROFILE("profile");

        private final String key;

        PoolSource(String key) {
            this.key = key;
        }

        private String key() {
            return key;
        }
    }

    private enum BulkDeleteAction {
        DELETE_UNUSED,
        CLEAR_ROOT,
        CLEAR_PROFILE
    }

    private record ManagedRewardPool(
            BountyEditorSnapshot.RewardPoolEntry entry,
            int index,
            PoolSource source) {
    }

    private record ItemOption(String id, String displayName) {
    }

    private record ButtonSpec(String label, int width, int color, Runnable action) {
    }

    private record TargetOption(
            String id, String displayName, String namespace, String warning) {
    }

    private enum TargetSelectorMode {
        ENTITY,
        BLOCK,
        ITEM,
        BIOME,
        CROP,
        FISHING,
        TRADE
    }

    private record BulkDeleteSummary(
            String title, int total, int referenced, String preview) {
    }
}
