package com.example.dailybounty.task;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.CropBlock;

import java.util.Set;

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
            return block instanceof CropBlock crop && crop.isMature(state);
        }
        if (block == Blocks.PUMPKIN || block == Blocks.MELON) {
            return true;
        }
        if (block == Blocks.SUGAR_CANE || block == Blocks.BAMBOO) {
            return stateBelow.isOf(block);
        }
        return false;
    }
}
