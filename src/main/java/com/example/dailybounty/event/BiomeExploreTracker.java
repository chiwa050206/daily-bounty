package com.example.dailybounty.event;

import com.example.dailybounty.task.TaskService;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.network.ServerPlayerEntity;

/**
 * Samples each online player's current biome once every five seconds.
 *
 * <p>No visited-biome history or player NBT is stored. Current tasks decide
 * whether the sampled exact biome ID advances any progress.</p>
 */
public final class BiomeExploreTracker {
    private static final int SAMPLE_INTERVAL_TICKS = 100;
    private static int tickCounter;

    private BiomeExploreTracker() {
    }

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (++tickCounter < SAMPLE_INTERVAL_TICKS) {
                return;
            }
            tickCounter = 0;

            for (ServerPlayerEntity player
                    : server.getPlayerManager().getPlayerList()) {
                player.getServerWorld()
                        .getBiome(player.getBlockPos())
                        .getKey()
                        .ifPresent(key -> TaskService.onBiomeVisited(
                                player, key.getValue()));
            }
        });
    }
}
