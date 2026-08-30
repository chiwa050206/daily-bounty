package com.example.dailybounty.event;

import com.example.dailybounty.DailyBountyMod;
import com.example.dailybounty.config.BountyConfig;
import com.example.dailybounty.data.BountyStateManager;
import com.example.dailybounty.data.PlayerBountyData;
import com.example.dailybounty.reputation.ReputationService;
import com.example.dailybounty.task.TaskService;
import com.example.dailybounty.util.TextUtil;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

/**
 * Sends delayed login summaries, cycle refresh notices and rate-limited
 * claimable reward reminders. All checks remain server-side.
 */
public final class BountyNotificationTracker {
    public static final long CLAIMABLE_REMINDER_COOLDOWN_MILLIS =
            10L * 60L * 1000L;

    private static final int LOGIN_DELAY_TICKS = 60;
    private static final int PERIODIC_CHECK_TICKS = 100;
    private static final Map<UUID, Integer> LOGIN_DELAYS = new HashMap<>();
    private static int periodicTickCounter;

    private BountyNotificationTracker() {
    }

    public static void register() {
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            ServerPlayerEntity player = handler.getPlayer();
            BountyStateManager state = BountyStateManager.get(server);
            PlayerBountyData data =
                    state.getOrCreatePlayer(player, DailyBountyMod.getConfig());
            if (data.synchronizeNotifiedCycleKeys()) {
                state.saveNow(server);
            }
            LOGIN_DELAYS.put(player.getUuid(), LOGIN_DELAY_TICKS);
        });
        ServerPlayConnectionEvents.DISCONNECT.register(
                (handler, server) ->
                        LOGIN_DELAYS.remove(handler.getPlayer().getUuid()));

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            processLoginDelays(server);
            if (++periodicTickCounter < PERIODIC_CHECK_TICKS) {
                return;
            }
            periodicTickCounter = 0;
            for (ServerPlayerEntity player
                    : server.getPlayerManager().getPlayerList()) {
                processPeriodicReminder(player);
            }
        });
    }

    /**
     * Used by config reload so reload itself never looks like a cycle refresh.
     */
    public static boolean synchronizeCycles(PlayerBountyData data) {
        return data.synchronizeNotifiedCycleKeys();
    }

    private static void processLoginDelays(MinecraftServer server) {
        Iterator<Map.Entry<UUID, Integer>> iterator =
                LOGIN_DELAYS.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<UUID, Integer> entry = iterator.next();
            ServerPlayerEntity player =
                    server.getPlayerManager().getPlayer(entry.getKey());
            if (player == null) {
                iterator.remove();
                continue;
            }
            int remaining = entry.getValue() - 1;
            if (remaining > 0) {
                entry.setValue(remaining);
                continue;
            }
            iterator.remove();
            sendLoginSummary(player);
        }
    }

    private static void sendLoginSummary(ServerPlayerEntity player) {
        BountyConfig config = DailyBountyMod.getConfig();
        BountyStateManager state = BountyStateManager.get(player.getEntityWorld().getServer());
        PlayerBountyData data = state.getOrCreatePlayer(player, config);
        if (!data.isBountyNotifyEnabled()) {
            return;
        }

        TaskService.BountySummary summary =
                TaskService.bountySummary(config, data);
        String rank = ReputationService.rankFor(
                data.getReputationTotal()).title();
        player.sendMessage(TextUtil.info(
                "欢迎回来，" + rank + "（声望 "
                        + data.getReputationTotal() + "）。今日 "
                        + summary.dailyCompleted() + "/" + summary.dailyTotal()
                        + "，本周 " + summary.weeklyCompleted()
                        + "/" + summary.weeklyTotal()
                        + "，可领取 " + summary.claimable() + " 个。"), false);
        if (summary.claimable() > 0) {
            player.sendMessage(TextUtil.info(
                    "输入 /bounty board 查看悬赏，或 /bounty claimall "
                            + "领取全部奖励。"), false);
            data.markClaimableReminder(System.currentTimeMillis());
            state.saveNow(player.getEntityWorld().getServer());
        } else {
            player.sendMessage(TextUtil.info(
                    "输入 /bounty board 查看当前悬赏。"), false);
        }
    }

    private static void processPeriodicReminder(ServerPlayerEntity player) {
        BountyConfig config = DailyBountyMod.getConfig();
        BountyStateManager state = BountyStateManager.get(player.getEntityWorld().getServer());
        PlayerBountyData data = state.getOrCreatePlayer(player, config);

        String notifiedDaily = data.getLastNotifiedDailyCycleKey();
        String notifiedWeekly = data.getLastNotifiedWeeklyCycleKey();
        boolean dailyChanged = !notifiedDaily.isBlank()
                && !notifiedDaily.equals(data.getLastDailyDate());
        boolean weeklyChanged = !notifiedWeekly.isBlank()
                && !notifiedWeekly.equals(data.getLastWeeklyKey());
        boolean cycleKeysChanged = data.synchronizeNotifiedCycleKeys();

        if (dailyChanged || weeklyChanged) {
            if (data.isBountyNotifyEnabled()) {
                String period = dailyChanged && weeklyChanged
                        ? "每日和每周" : dailyChanged ? "新的每日" : "新的每周";
                player.sendMessage(TextUtil.info(
                        period + "悬赏已刷新。输入 /bounty board 查看。"), false);
                data.markClaimableReminder(System.currentTimeMillis());
            }
            state.saveNow(player.getEntityWorld().getServer());
            return;
        }
        if (cycleKeysChanged) {
            state.saveNow(player.getEntityWorld().getServer());
        }
        if (!data.isBountyNotifyEnabled()) {
            return;
        }

        int claimable = TaskService.bountySummary(config, data).claimable();
        if (claimable <= 0) {
            return;
        }
        long now = System.currentTimeMillis();
        long previous = data.getLastClaimableReminderMillis();
        boolean cooldownElapsed = previous <= 0
                || now < previous
                || now - previous >= CLAIMABLE_REMINDER_COOLDOWN_MILLIS;
        if (!cooldownElapsed) {
            return;
        }

        player.sendMessage(TextUtil.claimableReminder(claimable), false);
        data.markClaimableReminder(now);
        state.saveNow(player.getEntityWorld().getServer());
    }
}
