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
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import java.util.List;

import static net.minecraft.commands.Commands.argument;
import static net.minecraft.commands.Commands.literal;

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
                                .then(argument("player", EntityArgument.player())
                                        .requires(Commands.hasPermission(
                                                Commands.LEVEL_GAMEMASTERS))
                                        .executes(context -> {
                                            ServerPlayer target =
                                                    EntityArgument.getPlayer(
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
                                .then(argument("player", EntityArgument.player())
                                        .requires(Commands.hasPermission(
                                                Commands.LEVEL_GAMEMASTERS))
                                        .executes(context -> {
                                            ServerPlayer target =
                                                    EntityArgument.getPlayer(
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
                                                    ServerPlayer target =
                                                            EntityArgument.getPlayer(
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
                                                SharedSuggestionProvider.suggest(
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
                                                SharedSuggestionProvider.suggest(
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
                                                SharedSuggestionProvider.suggest(TaskService.taskIds(), builder))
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
                                .requires(Commands.hasPermission(
                                        Commands.LEVEL_GAMEMASTERS))
                                .executes(context -> reload(context.getSource())))
                        .then(literal("givebook")
                                .requires(Commands.hasPermission(
                                        Commands.LEVEL_GAMEMASTERS))
                                .executes(context -> withPlayer(
                                        context.getSource(), player -> {
                                            DailyBountyItems.giveManual(player);
                                            player.sendSystemMessage(TextUtil.success(
                                                    "已获得一份悬赏手册。"), false);
                                            return 1;
                                        })))
                        .then(literal("giveeditor")
                                .requires(Commands.hasPermission(
                                        Commands.LEVEL_GAMEMASTERS))
                                .executes(context -> withPlayer(
                                        context.getSource(),
                                        BountyCommand::giveEditorSelf))
                                .then(argument("player", EntityArgument.player())
                                        .executes(context -> giveEditor(
                                                context.getSource(),
                                                EntityArgument.getPlayer(
                                                        context, "player")))))
                        .then(literal("reroll")
                                .requires(Commands.hasPermission(
                                        Commands.LEVEL_GAMEMASTERS))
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
                                .requires(Commands.hasPermission(
                                        Commands.LEVEL_GAMEMASTERS))
                                .then(argument("player", EntityArgument.player())
                                        .executes(context -> reset(
                                                context.getSource(),
                                                EntityArgument.getPlayer(context, "player")))))
                        .then(literal("debug")
                                .requires(Commands.hasPermission(
                                        Commands.LEVEL_GAMEMASTERS))
                                .executes(context -> debug(context.getSource())))
                )
        );
    }

    private static int showHelp(CommandSourceStack source) {
        source.sendSuccess(() -> TextUtil.info("可用指令："), false);
        source.sendSuccess(() -> Component.literal(
                "/bounty gui（推荐自定义面板）| menu（旧箱子菜单）| board | list | daily | weekly "
                        + "| progress | info <taskId> "
                        + "| submit <taskId> [amount] | submitall "
                        + "| claim <taskId> | claimall | stats | rank | top "
                        + "| history [page] | notify [on|off|status] | mode")
                .withStyle(ChatFormatting.YELLOW), false);
        return 1;
    }

    private static int claimAllUsage(CommandSourceStack source) {
        source.sendFailure(TextUtil.error("/bounty claimall 不需要任务 ID。"));
        source.sendSuccess(() -> TextUtil.info(
                "如果要领取单个任务，请使用 /bounty claim <taskId>。"), false);
        return 0;
    }

    private static int mode(CommandSourceStack source) {
        BountyConfig config = DailyBountyMod.getConfig();
        int validDaily = config.getSelectableDailyCandidates(false).size();
        int validWeekly = config.getSelectableWeeklyCandidates(false).size();
        source.sendSuccess(() -> TextUtil.info("任务系统模式："), false);
        source.sendSuccess(() -> Component.literal(
                "  schemaVersion："
                        + (config.getSchemaVersion() == null
                        ? "未设置" : config.getSchemaVersion())
                        + "，配置类型：" + config.getConfigTypeName())
                .withStyle(ChatFormatting.GRAY), false);
        source.sendSuccess(() -> Component.literal(
                "  mode：" + config.getMode()
                        + "，rewardProfile：" + config.getRewardProfile())
                .withStyle(ChatFormatting.GRAY), false);
        source.sendSuccess(() -> Component.literal(
                "  每日任务数：" + (config.isPoolMode()
                        ? config.getDailySelectionCount()
                        : config.getDailyCandidates().size())
                        + "，每周任务数：" + (config.isPoolMode()
                        ? config.getWeeklySelectionCount()
                        : config.getWeeklyCandidates().size()))
                .withStyle(ChatFormatting.GRAY), false);
        source.sendSuccess(() -> Component.literal(
                "  每日槽位：" + slotSummary(config, true))
                .withStyle(ChatFormatting.GRAY), false);
        source.sendSuccess(() -> Component.literal(
                "  每周槽位：" + slotSummary(config, false))
                .withStyle(ChatFormatting.GRAY), false);
        source.sendSuccess(() -> Component.literal(
                "  候选：daily " + config.getDailyCandidates().size()
                        + "（有效 " + validDaily + "），weekly "
                        + config.getWeeklyCandidates().size()
                        + "（有效 " + validWeekly + "）")
                .withStyle(ChatFormatting.DARK_GRAY), false);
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

    private static int reload(CommandSourceStack source) {
        DailyBountyMod.reloadConfig();
        BountyConfig config = DailyBountyMod.getConfig();
        config.bindRuntimeRegistries(source.getServer().registryAccess());
        BountyStateManager state = BountyStateManager.get(source.getServer());
        int repairedPlayers = state.refreshAndReconcileAllPlayers(
                source.getServer(), config);
        for (ServerPlayer player : source.getServer().getPlayerList().getPlayers()) {
            BountyNotificationTracker.synchronizeCycles(
                    state.getOrCreatePlayer(player, config));
            FishingProgressTracker.resetBaseline(player);
            TradeProgressTracker.resetBaseline(player);
        }
        state.saveNow(source.getServer());
        source.sendSuccess(() -> TextUtil.success("配置已重新加载："
                + config.getDailyCandidates().size() + " 个每日候选，"
                + config.getWeeklyCandidates().size() + " 个每周候选；已修复 "
                + repairedPlayers + " 个玩家悬赏选择状态。"), true);
        return 1;
    }

    private static int reset(CommandSourceStack source, ServerPlayer target) {
        BountyStateManager state = BountyStateManager.get(source.getServer());
        state.resetPlayer(
                source.getServer(), target.getUUID(), DailyBountyMod.getConfig());
        FishingProgressTracker.resetBaseline(target);
        TradeProgressTracker.resetBaseline(target);
        InventoryProgressTracker.resetBaseline(target);
        state.saveNow(source.getServer());
        source.sendSuccess(() -> TextUtil.success("已重置 "
                + target.getGameProfile().name() + " 的全部悬赏档案。"), true);
        target.sendSystemMessage(TextUtil.info("你的全部悬赏档案已被管理员重置。"), false);
        return 1;
    }

    private static int giveEditor(
            CommandSourceStack source, ServerPlayer target) {
        ServerPlayer executor = source.getPlayer();
        if (executor != null && !executor.isCreative()) {
            source.sendFailure(TextUtil.error(
                    "悬赏编辑器只能给予创造模式管理员。"));
            return 0;
        }
        if (!target.isCreative()) {
            source.sendFailure(TextUtil.error(
                    "目标玩家必须处于创造模式才能获得悬赏编辑器。"));
            return 0;
        }
        DailyBountyItems.giveEditor(target);
        source.sendSuccess(() -> TextUtil.success("已给予 "
                + target.getGameProfile().name() + " 悬赏编辑器。"), true);
        target.sendSystemMessage(TextUtil.info("你获得了悬赏编辑器。"), false);
        return 1;
    }

    private static int giveEditorSelf(ServerPlayer player) {
        if (!player.isCreative()) {
            player.sendSystemMessage(TextUtil.error(
                    "悬赏编辑器只能给予创造模式管理员。"), false);
            return 0;
        }
        DailyBountyItems.giveEditor(player);
        player.sendSystemMessage(TextUtil.success("已获得悬赏编辑器。"), false);
        return 1;
    }

    private static int debug(CommandSourceStack source) {
        BountyConfig config = DailyBountyMod.getConfig();
        BountyStateManager state = BountyStateManager.get(source.getServer());
        source.sendSuccess(() -> TextUtil.info("调试信息："), false);
        source.sendSuccess(() -> Component.literal(
                "  配置类型：" + (config.isPoolMode() ? "任务池" : "旧固定")
                        + "，每日候选：" + config.getDailyCandidates().size()
                        + "，每周候选：" + config.getWeeklyCandidates().size())
                .withStyle(ChatFormatting.GRAY), false);
        source.sendSuccess(() -> Component.literal("  配置路径："
                + BountyConfig.getPath().toAbsolutePath()).withStyle(ChatFormatting.GRAY), false);
        source.sendSuccess(() -> Component.literal("  已保存玩家数据："
                + state.getPlayerCount()).withStyle(ChatFormatting.GRAY), false);
        ServerPlayer player = source.getPlayer();
        if (player != null) {
            PlayerBountyData data = state.getOrCreatePlayer(player, config);
            long timeOfDay = BountyStateManager.currentOverworldTime(source.getServer());
            long worldDay = Math.floorDiv(timeOfDay, 24_000L);
            source.sendSuccess(() -> Component.literal(
                    "  world day：" + worldDay
                            + "，daily key：" + data.getLastDailyDate()
                            + "，weekly key：" + data.getLastWeeklyKey())
                    .withStyle(ChatFormatting.GRAY), false);
            source.sendSuccess(() -> Component.literal(
                    "  selected daily：" + data.getSelectedDailyTaskIds())
                    .withStyle(ChatFormatting.GRAY), false);
            source.sendSuccess(() -> Component.literal(
                    "  selected weekly：" + data.getSelectedWeeklyTaskIds())
                    .withStyle(ChatFormatting.GRAY), false);
        }
        return 1;
    }

    private static int withPlayer(CommandSourceStack source, PlayerAction action) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            source.sendFailure(TextUtil.error("该指令只能由玩家执行。"));
            return 0;
        }
        return action.run(player);
    }

    @FunctionalInterface
    private interface PlayerAction {
        int run(ServerPlayer player);
    }
}
