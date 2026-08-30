package com.example.dailybounty.task;

import java.util.Set;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Stable first-version rules for player-harvested vanilla crops.
 */
public final class HarvestCropRules {
    private static final Set<String> SUPPORTED_TARGETS = Set.of(
            "minecraft:wheat",
            "minecraft:carrots",
            "minecraft:potatoes",
            "minecraft:beetroots",
            "minecraft:pumpkin",
            "minecraft:melon",
            "minecraft:sugar_cane",
            "minecraft:bamboo"
    );

    private HarvestCropRules() {
    }

    public static boolean isSupportedTarget(String target) {
        return target != null && SUPPORTED_TARGETS.contains(target);
    }

    /**
     * The supplied state is the state before the successful player break.
     * Sugar cane and bamboo count only when another segment remains below.
     */
    public static boolean isHarvestable(BlockState state, BlockState stateBelow) {
        Block block = state.getBlock();
        if (block == Blocks.WHEAT
                || block == Blocks.CARROTS
                || block == Blocks.POTATOES
                || block == Blocks.BEETROOTS) {
            return block instanceof CropBlock crop && crop.isMaxAge(state);
        }
        if (block == Blocks.PUMPKIN || block == Blocks.MELON) {
            return true;
        }
        if (block == Blocks.SUGAR_CANE || block == Blocks.BAMBOO) {
            return stateBelow.is(block);
        }
        return false;
    }
}
