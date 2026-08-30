package com.example.dailybounty.event;

import com.example.dailybounty.task.TaskService;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.server.level.ServerPlayer;

/**
 * Fabric event adapters. Core progress rules stay in TaskService so this class
 * remains small and mixin-free.
 */
public final class BountyEventHandler {
    private BountyEventHandler() {
    }

    public static void registerKillEvents() {
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, damageSource) -> {
            if (damageSource.getEntity() instanceof ServerPlayer player) {
                TaskService.onEntityKilled(player, entity);
            }
        });
    }

    public static void registerBlockEvents() {
        PlayerBlockBreakEvents.AFTER.register((world, player, position, state, blockEntity) -> {
            if (!world.isClientSide() && player instanceof ServerPlayer serverPlayer) {
                TaskService.onBlockMined(serverPlayer, state.getBlock());
                TaskService.onCropHarvested(
                        serverPlayer, state, world.getBlockState(position.below()));
            }
        });
    }
}
