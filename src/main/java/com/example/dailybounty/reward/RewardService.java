package com.example.dailybounty.reward;

import com.example.dailybounty.DailyBountyMod;
import com.example.dailybounty.config.RewardDefinition;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Validates and grants rewards. PlayerInventory.offerOrDrop guarantees that
 * overflow is dropped at the player's position rather than silently lost.
 */
public final class RewardService {
    private RewardService() {
    }

    public static boolean canGrant(List<RewardDefinition> rewards) {
        if (rewards == null || rewards.isEmpty()) {
            return false;
        }
        for (RewardDefinition reward : rewards) {
            if (reward == null || reward.type == null) {
                return false;
            }
            if (reward.type == RewardDefinition.RewardType.ITEM) {
                Identifier id = Identifier.tryParse(reward.item);
                if (id == null || !BuiltInRegistries.ITEM.containsKey(id)
                        || reward.count == null || reward.count <= 0) {
                    return false;
                }
            } else if (reward.amount == null || reward.amount <= 0) {
                return false;
            }
        }
        return true;
    }

    public static List<String> grant(ServerPlayer player, List<RewardDefinition> rewards) {
        List<String> descriptions = new ArrayList<>();
        for (RewardDefinition reward : rewards) {
            switch (reward.type) {
                case ITEM -> {
                    Identifier id = Identifier.parse(reward.item);
                    Item item = BuiltInRegistries.ITEM.getValue(id);
                    int remaining = reward.count;
                    while (remaining > 0) {
                        int stackSize = Math.min(remaining, item.getDefaultMaxStackSize());
                        player.getInventory().placeItemBackInInventory(new ItemStack(item, stackSize));
                        remaining -= stackSize;
                    }
                    descriptions.add(reward.item + " x" + reward.count);
                }
                case XP -> {
                    player.giveExperiencePoints(reward.amount);
                    descriptions.add("经验值 x" + reward.amount);
                }
            }
        }
        DailyBountyMod.LOGGER.info("Granted bounty rewards to {}: {}",
                player.getGameProfile().name(), String.join(", ", descriptions));
        return descriptions;
    }
}
