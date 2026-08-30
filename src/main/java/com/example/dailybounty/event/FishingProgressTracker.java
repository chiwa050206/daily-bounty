package com.example.dailybounty.event;

import com.example.dailybounty.task.TaskService;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Samples the persistent vanilla fish-caught statistic once per second.
 *
 * <p>The first observation is always a baseline. Reloading or rerolling also
 * refreshes the baseline, so historical stat values are never backfilled into
 * a newly assigned fishing task.</p>
 */
public final class FishingProgressTracker {
    private static final Map<UUID, Integer> BASELINES = new HashMap<>();
    private static int tickCounter;

    private FishingProgressTracker() {
    }

    public static void register() {
        ServerPlayConnectionEvents.JOIN.register(
                (handler, sender, server) -> resetBaseline(handler.getPlayer()));
        ServerPlayConnectionEvents.DISCONNECT.register(
                (handler, server) -> BASELINES.remove(handler.getPlayer().getUUID()));

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (++tickCounter < 20) {
                return;
            }
            tickCounter = 0;

            Set<UUID> online = new HashSet<>();
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                online.add(player.getUUID());
                sample(player);
            }
            BASELINES.keySet().removeIf(id -> !online.contains(id));
        });
    }

    public static void resetBaseline(ServerPlayer player) {
        BASELINES.put(player.getUUID(), fishCaughtStat(player));
    }

    private static void sample(ServerPlayer player) {
        int current = fishCaughtStat(player);
        Integer previous = BASELINES.put(player.getUUID(), current);
        if (previous == null || current <= previous) {
            return;
        }
        TaskService.onFishCaught(player, current - previous);
    }

    private static int fishCaughtStat(ServerPlayer player) {
        return player.getStats().getValue(Stats.CUSTOM, Stats.FISH_CAUGHT);
    }
}
