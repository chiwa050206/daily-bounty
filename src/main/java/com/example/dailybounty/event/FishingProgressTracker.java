package com.example.dailybounty.event;

import com.example.dailybounty.task.TaskService;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.stat.Stats;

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
                (handler, server) -> BASELINES.remove(handler.getPlayer().getUuid()));

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (++tickCounter < 20) {
                return;
            }
            tickCounter = 0;

            Set<UUID> online = new HashSet<>();
            for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
                online.add(player.getUuid());
                sample(player);
            }
            BASELINES.keySet().removeIf(id -> !online.contains(id));
        });
    }

    public static void resetBaseline(ServerPlayerEntity player) {
        BASELINES.put(player.getUuid(), fishCaughtStat(player));
    }

    private static void sample(ServerPlayerEntity player) {
        int current = fishCaughtStat(player);
        Integer previous = BASELINES.put(player.getUuid(), current);
        if (previous == null || current <= previous) {
            return;
        }
        TaskService.onFishCaught(player, current - previous);
    }

    private static int fishCaughtStat(ServerPlayerEntity player) {
        return player.getStatHandler().getStat(Stats.CUSTOM, Stats.FISH_CAUGHT);
    }
}
