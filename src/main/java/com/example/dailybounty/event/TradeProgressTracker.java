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
 * Samples the persistent vanilla merchant-trade statistic once per second.
 * The first observation and explicit task resets establish a baseline only.
 */
public final class TradeProgressTracker {
    private static final Map<UUID, Integer> BASELINES = new HashMap<>();
    private static int tickCounter;

    private TradeProgressTracker() {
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
            for (ServerPlayerEntity player
                    : server.getPlayerManager().getPlayerList()) {
                online.add(player.getUuid());
                sample(player);
            }
            BASELINES.keySet().removeIf(id -> !online.contains(id));
        });
    }

    public static void resetBaseline(ServerPlayerEntity player) {
        BASELINES.put(player.getUuid(), tradedStat(player));
    }

    private static void sample(ServerPlayerEntity player) {
        int current = tradedStat(player);
        Integer previous = BASELINES.put(player.getUuid(), current);
        if (previous == null || current <= previous) {
            return;
        }
        TaskService.onVillagerTrade(player, current - previous);
    }

    private static int tradedStat(ServerPlayerEntity player) {
        return player.getStatHandler().getStat(
                Stats.CUSTOM, Stats.TRADED_WITH_VILLAGER);
    }
}
