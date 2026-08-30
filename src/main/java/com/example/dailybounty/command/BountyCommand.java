package com.example.dailybounty.command;

import com.example.dailybounty.DailyBountyMod;
import com.example.dailybounty.config.BountyConfig;
import com.example.dailybounty.config.CategorySlot;
import com.example.dailybounty.data.BountyStateManager;
import com.example.dailybounty.data.PlayerBountyData;
import com.example.dailybounty.event.BountyNotificationTracker;
import com.example.dailybounty.event.FishingProgressTracker;
import com.example.dailybounty.event.InventoryProgressTracker;
import com.example.dailybounty.event.TradeProgressTracker;
import com.example.dailybounty.gui.BountyGuiService;
import com.example.dailybounty.item.DailyBountyItems;
import com.example.dailybounty.task.TaskService;
import com.example.dailybounty.util.TextUtil;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.command.CommandSource;
import net.minecraft.command.argument.EntityArgumentType;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

import java.util.List;

import static net.minecraft.server.command.CommandManager.argument;
import static net.minecraft.server.command.CommandManager.literal;

/**
 * Registers the /bounty command tree with Brigadier.
 */
public final class BountyCommand {
    private BountyCommand() {
    }

    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                dispatcher.register(literal("bounty")
                        .executes(context -> showHelp(context.getSource()))
                        .then(literal("gui")
                                .executes(context -> withPlayer(
                                        context.getSource(), player -> {
                                            BountyGuiService.open(player);
                                            return 1;
                                        })))
                        .then(literal("menu")
                                .executes(context -> withPlayer(
                                        context.getSource(), player -> {
                                            BountyGuiService.openLegacy(player);
                                            return 1;
                                        })))
                        .then(literal("board")
                                .executes(context -> withPlayer(context.getSource(), player -> {
                                    TaskService.showBoard(player);
                                    return 1;
                                })))
                        .then(literal("list")
                                .executes(context -> withPlayer(context.getSource(), player -> {
                                    TaskService.showAll(player);
                                    return 1;
                                })))
                        .then(literal("daily")
                                .executes(context -> withPlayer(context.getSource(), player -> {
                                    TaskService.showDaily(player);
                                    return 1;
                                })))
                        .then(literal("weekly")
                                .executes(context -> withPlayer(context.getSource(), player -> {
                                    TaskService.showWeekly(player);
                                    return 1;
                                })))
                        .then(literal("progress")
                                .executes(context -> withPlayer(context.getSource(), player -> {
                                    TaskService.showProgress(player);
                                    return 1;
                                })))
                        .then(literal("stats")
                                .executes(context -> withPlayer(
                                        context.getSource(), player -> {
                                            TaskService.showStats(player, player);
                                            return 1;
                                        }))
                                .then(argument("player", EntityArgumentType.player())
                                        .requires(CommandManager.requirePermissionLevel(
                                                CommandManager.GAMEMASTERS_CHECK))
                                        .executes(context -> {
                                            ServerPlayerEntity target =
                                                    EntityArgumentType.getPlayer(
                                                            context, "player");
                                            return withPlayer(
                                                    context.getSource(), viewer -> {
                                                        TaskService.showStats(
                                                                viewer, target);
                                                        return 1;
                                                    });
                                        })))
                        .then(literal("rank")
                                .executes(context -> withPlayer(
                                        context.getSource(), player -> {
                                            TaskService.showRank(player);
                                            return 1;
                                        })))
                        .then(literal("top")
                                .executes(context -> withPlayer(
                                        context.getSource(), player -> {
                                            TaskService.showTop(player);
                                            return 1;
                                        })))
                        .then(literal("history")
                                .executes(context -> withPlayer(
                                        context.getSource(), player -> {
                                            TaskService.showHistory(player, player, 1);
                                            return 1;
                                        }))
                                .then(argument(
                                        "page", IntegerArgumentType.integer(1))
                                        .executes(context -> withPlayer(
                                                context.getSource(), player -> {
                                                    TaskService.showHistory(
                                                            player,
                                                            player,
                                                            IntegerArgumentType.getInteger(
                                                                    context, "page"));
                                                    return 1;
                                                })))
                                .then(argument("player", EntityArgumentType.player())
                                        .requires(CommandManager.requirePermissionLevel(
                                                CommandManager.GAMEMASTERS_CHECK))
                                        .executes(context -> {
                                            ServerPlayerEntity target =
                                                    EntityArgumentType.getPlayer(
                                                            context, "player");
                                            return withPlayer(
                                                    context.getSource(), viewer -> {
                                                        TaskService.showHistory(
                                                                viewer, target, 1);
                                                        return 1;
                                                    });
                                        })
                                        .then(argument(
                                                "page",
                                                IntegerArgumentType.integer(1))
                                                .executes(context -> {
                                                    ServerPlayerEntity target =
                                                            EntityArgumentType.getPlayer(
                                                                    context, "player");
                                                    int page =
                                                            IntegerArgumentType.getInteger(
                                                                    context, "page");
                                                    return withPlayer(
                                                            context.getSource(), viewer -> {
                                                                TaskService.showHistory(
                                                                        viewer,
                                                                        target,
                                                                        page);
                                                                return 1;
                                                            });
                                                }))))
                        .then(literal("notify")
                                .executes(context -> withPlayer(
                                        context.getSource(), player -> {
                                            TaskService.showNotifyStatus(player);
                                            return 1;
                                        }))
                                .then(literal("on")
                                        .executes(context -> withPlayer(
                                                context.getSource(), player ->
                                                        TaskService.setNotifyEnabled(
                                                                player, true))))
                                .then(literal("off")
                                        .executes(context -> withPlayer(
                                                context.getSource(), player ->
                                                        TaskService.setNotifyEnabled(
                                                                player, false))))
                                .then(literal("status")
                                        .executes(context -> withPlayer(
                                                context.getSource(), player -> {
                                                    TaskService.showNotifyStatus(
                                                            player);
                                                    return 1;
                                                }))))
                        .then(literal("info")
                                .then(argument("taskId", StringArgumentType.word())
                                        .suggests((context, builder) ->
                                                CommandSource.suggestMatching(
                                                        TaskService.taskIds(), builder))
                                        .executes(context -> withPlayer(
                                                context.getSource(), player -> {
                                                    TaskService.showInfo(
                                                            player,
                                                            StringArgumentType.getString(
                                                                    context, "taskId"));
                                                    return 1;
                                                }))))
                        .then(literal("submit")
                                .then(argument("taskId", StringArgumentType.word())
                                        .suggests((context, builder) ->
                                                CommandSource.suggestMatching(
                                                        TaskService.taskIds(), builder))
                                        .executes(context -> withPlayer(
                                                context.getSource(), player ->
                                                        TaskService.submit(
                                                                player,
                                                                StringArgumentType.getString(
                                                                        context, "taskId"),
                                                                null) ? 1 : 0))
                                        .then(argument("amount", IntegerArgumentType.integer())
                                                .executes(context -> withPlayer(
                                                        context.getSource(), player ->
                                                                TaskService.submit(
                                                                        player,
                                                                        StringArgumentType.getString(
                                                                                context, "taskId"),
                                                                        IntegerArgumentType.getInteger(
                                                                                context, "amount"))
                                                                        ? 1 : 0)))))
                        .then(literal("submitall")
                                .executes(context -> withPlayer(
                                        context.getSource(), TaskService::submitAll)))
                        .then(literal("claim")
                                .then(argument("taskId", StringArgumentType.word())
                                        .suggests((context, builder) ->
                                                CommandSource.suggestMatching(TaskService.taskIds(), builder))
                                        .executes(context -> withPlayer(context.getSource(), player ->
                                                TaskService.claim(player,
                                                        StringArgumentType.getString(context, "taskId")) ? 1 : 0))))
                        .then(literal("claimall")
                                .executes(context -> withPlayer(context.getSource(),
                                        TaskService::claimAll))
                                .then(argument("unexpected", StringArgumentType.greedyString())
                                        .executes(context ->
                                                claimAllUsage(context.getSource()))))
                        .then(literal("mode")
                                .executes(context -> mode(context.getSource())))
                        .then(literal("reload")
                                .requires(CommandManager.requirePermissionLevel(
                                        CommandManager.GAMEMASTERS_CHECK))
                                .executes(context -> reload(context.getSource())))
                        .then(literal("givebook")
                                .requires(CommandManager.requirePermissionLevel(
                                        CommandManager.GAMEMASTERS_CHECK))
                                .executes(context -> withPlayer(
                                        context.getSource(), player -> {
                                            DailyBountyItems.giveManual(player);
                                            player.sendMessage(TextUtil.success(
                                                    "已获得一份悬赏手册。"), false);
                                            return 1;
                                        })))
                        .then(literal("giveeditor")
                                .requires(CommandManager.requirePermissionLevel(
                                        CommandManager.GAMEMASTERS_CHECK))
                                .executes(context -> withPlayer(
                                        context.getSource(),
                                        BountyCommand::giveEditorSelf))
                                .then(argument("player", EntityArgumentType.player())
                                        .executes(context -> giveEditor(
                                                context.getSource(),
                                                EntityArgumentType.getPlayer(
                                                        context, "player")))))
                        .then(literal("reroll")
                                .requires(CommandManager.requirePermissionLevel(
                                        CommandManager.GAMEMASTERS_CHECK))
                                .then(literal("daily")
                                        .executes(context -> withPlayer(
                                                context.getSource(), player ->
                                                        TaskService.reroll(
                                                                player, true, false))))
                                .then(literal("weekly")
                                        .executes(context -> withPlayer(
                                                context.getSource(), player ->
                                                        TaskService.reroll(
                                                                player, false, true))))
                                .then(literal("all")
                                        .executes(context -> withPlayer(
                                                context.getSource(), player ->
                                                        TaskService.reroll(
                                                                player, true, true)))))
                        .then(literal("reset")
                                .requires(CommandManager.requirePermissionLevel(
                                        CommandManager.GAMEMASTERS_CHECK))
                                .then(argument("player", EntityArgumentType.player())
                                        .executes(context -> reset(
                                                context.getSource(),
                                                EntityArgumentType.getPlayer(context, "player")))))
                        .then(literal("debug")
                                .requires(CommandManager.requirePermissionLevel(
                                        CommandManager.GAMEMASTERS_CHECK))
                                .executes(context -> debug(context.getSource())))
                )
        );
    }

    private static int showHelp(ServerCommandSource source) {
        source.sendFeedback(() -> TextUtil.info("可用指令："), false);
        source.sendFeedback(() -> Text.literal(
                "/bounty gui（推荐自定义面板）| menu（旧箱子菜单）| board | list | daily | weekly "
                        + "| progress | info <taskId> "
                        + "| submit <taskId> [amount] | submitall "
                        + "| claim <taskId> | claimall | stats | rank | top "
                        + "| history [page] | notify [on|off|status] | mode")
                .formatted(Formatting.YELLOW), false);
        return 1;
    }

    private static int claimAllUsage(ServerCommandSource source) {
        source.sendError(TextUtil.error("/bounty claimall 不需要任务 ID。"));
        source.sendFeedback(() -> TextUtil.info(
                "如果要领取单个任务，请使用 /bounty claim <taskId>。"), false);
        return 0;
    }

    private static int mode(ServerCommandSource source) {
        BountyConfig config = DailyBountyMod.getConfig();
        int validDaily = config.getSelectableDailyCandidates(false).size();
        int validWeekly = config.getSelectableWeeklyCandidates(false).size();
        source.sendFeedback(() -> TextUtil.info("任务系统模式："), false);
        source.sendFeedback(() -> Text.literal(
                "  schemaVersion："
                        + (config.getSchemaVersion() == null
                        ? "未设置" : config.getSchemaVersion())
                        + "，配置类型：" + config.getConfigTypeName())
                .formatted(Formatting.GRAY), false);
        source.sendFeedback(() -> Text.literal(
                "  mode：" + config.getMode()
                        + "，rewardProfile：" + config.getRewardProfile())
                .formatted(Formatting.GRAY), false);
        source.sendFeedback(() -> Text.literal(
                "  每日任务数：" + (config.isPoolMode()
                        ? config.getDailySelectionCount()
                        : config.getDailyCandidates().size())
                        + "，每周任务数：" + (config.isPoolMode()
                        ? config.getWeeklySelectionCount()
                        : config.getWeeklyCandidates().size()))
                .formatted(Formatting.GRAY), false);
        source.sendFeedback(() -> Text.literal(
                "  每日槽位：" + slotSummary(config, true))
                .formatted(Formatting.GRAY), false);
        source.sendFeedback(() -> Text.literal(
                "  每周槽位：" + slotSummary(config, false))
                .formatted(Formatting.GRAY), false);
        source.sendFeedback(() -> Text.literal(
                "  候选：daily " + config.getDailyCandidates().size()
                        + "（有效 " + validDaily + "），weekly "
                        + config.getWeeklyCandidates().size()
                        + "（有效 " + validWeekly + "）")
                .formatted(Formatting.DARK_GRAY), false);
        return 1;
    }

    private static String slotSummary(BountyConfig config, boolean daily) {
        if (!config.isPoolMode()) {
            return "固定任务";
        }
        if (!config.isCategoryPoolMode()) {
            return daily ? "v2：战斗至少 2，挖掘至少 2，其余 flex"
                    : "v2：战斗至少 1，挖掘至少 1，其余 flex";
        }
        List<CategorySlot> slots =
                daily ? config.getDailySlots() : config.getWeeklySlots();
        return slots.stream()
                .map(slot -> slot.category.displayName() + " x" + slot.count)
                .reduce((left, right) -> left + "，" + right)
                .orElse("无");
    }

    private static int reload(ServerCommandSource source) {
        DailyBountyMod.reloadConfig();
        BountyConfig config = DailyBountyMod.getConfig();
        config.bindRuntimeRegistries(source.getServer().getRegistryManager());
        BountyStateManager state = BountyStateManager.get(source.getServer());
        int repairedPlayers = state.refreshAndReconcileAllPlayers(
                source.getServer(), config);
        for (ServerPlayerEntity player : source.getServer().getPlayerManager().getPlayerList()) {
            BountyNotificationTracker.synchronizeCycles(
                    state.getOrCreatePlayer(player, config));
            FishingProgressTracker.resetBaseline(player);
            TradeProgressTracker.resetBaseline(player);
        }
        state.saveNow(source.getServer());
        source.sendFeedback(() -> TextUtil.success("配置已重新加载："
                + config.getDailyCandidates().size() + " 个每日候选，"
                + config.getWeeklyCandidates().size() + " 个每周候选；已修复 "
                + repairedPlayers + " 个玩家悬赏选择状态。"), true);
        return 1;
    }

    private static int reset(ServerCommandSource source, ServerPlayerEntity target) {
        BountyStateManager state = BountyStateManager.get(source.getServer());
        state.resetPlayer(
                source.getServer(), target.getUuid(), DailyBountyMod.getConfig());
        FishingProgressTracker.resetBaseline(target);
        TradeProgressTracker.resetBaseline(target);
        InventoryProgressTracker.resetBaseline(target);
        state.saveNow(source.getServer());
        source.sendFeedback(() -> TextUtil.success("已重置 "
                + target.getGameProfile().name() + " 的全部悬赏档案。"), true);
        target.sendMessage(TextUtil.info("你的全部悬赏档案已被管理员重置。"), false);
        return 1;
    }

    private static int giveEditor(
            ServerCommandSource source, ServerPlayerEntity target) {
        ServerPlayerEntity executor = source.getPlayer();
        if (executor != null && !executor.isCreative()) {
            source.sendError(TextUtil.error(
                    "悬赏编辑器只能给予创造模式管理员。"));
            return 0;
        }
        if (!target.isCreative()) {
            source.sendError(TextUtil.error(
                    "目标玩家必须处于创造模式才能获得悬赏编辑器。"));
            return 0;
        }
        DailyBountyItems.giveEditor(target);
        source.sendFeedback(() -> TextUtil.success("已给予 "
                + target.getGameProfile().name() + " 悬赏编辑器。"), true);
        target.sendMessage(TextUtil.info("你获得了悬赏编辑器。"), false);
        return 1;
    }

    private static int giveEditorSelf(ServerPlayerEntity player) {
        if (!player.isCreative()) {
            player.sendMessage(TextUtil.error(
                    "悬赏编辑器只能给予创造模式管理员。"), false);
            return 0;
        }
        DailyBountyItems.giveEditor(player);
        player.sendMessage(TextUtil.success("已获得悬赏编辑器。"), false);
        return 1;
    }

    private static int debug(ServerCommandSource source) {
        BountyConfig config = DailyBountyMod.getConfig();
        BountyStateManager state = BountyStateManager.get(source.getServer());
        source.sendFeedback(() -> TextUtil.info("调试信息："), false);
        source.sendFeedback(() -> Text.literal(
                "  配置类型：" + (config.isPoolMode() ? "任务池" : "旧固定")
                        + "，每日候选：" + config.getDailyCandidates().size()
                        + "，每周候选：" + config.getWeeklyCandidates().size())
                .formatted(Formatting.GRAY), false);
        source.sendFeedback(() -> Text.literal("  配置路径："
                + BountyConfig.getPath().toAbsolutePath()).formatted(Formatting.GRAY), false);
        source.sendFeedback(() -> Text.literal("  已保存玩家数据："
                + state.getPlayerCount()).formatted(Formatting.GRAY), false);
        ServerPlayerEntity player = source.getPlayer();
        if (player != null) {
            PlayerBountyData data = state.getOrCreatePlayer(player, config);
            long timeOfDay = source.getServer().getOverworld().getTimeOfDay();
            long worldDay = Math.floorDiv(timeOfDay, 24_000L);
            source.sendFeedback(() -> Text.literal(
                    "  world day：" + worldDay
                            + "，daily key：" + data.getLastDailyDate()
                            + "，weekly key：" + data.getLastWeeklyKey())
                    .formatted(Formatting.GRAY), false);
            source.sendFeedback(() -> Text.literal(
                    "  selected daily：" + data.getSelectedDailyTaskIds())
                    .formatted(Formatting.GRAY), false);
            source.sendFeedback(() -> Text.literal(
                    "  selected weekly：" + data.getSelectedWeeklyTaskIds())
                    .formatted(Formatting.GRAY), false);
        }
        return 1;
    }

    private static int withPlayer(ServerCommandSource source, PlayerAction action) {
        ServerPlayerEntity player = source.getPlayer();
        if (player == null) {
            source.sendError(TextUtil.error("该指令只能由玩家执行。"));
            return 0;
        }
        return action.run(player);
    }

    @FunctionalInterface
    private interface PlayerAction {
        int run(ServerPlayerEntity player);
    }
}
