package com.example.dailybounty.reward;

import com.example.dailybounty.DailyBountyMod;
import com.example.dailybounty.config.RewardDefinition;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.List;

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
                if (id == null || !Registries.ITEM.containsId(id)
                        || reward.count == null || reward.count <= 0) {
                    return false;
                }
            } else if (reward.amount == null || reward.amount <= 0) {
                return false;
            }
        }
        return true;
    }

    public static List<String> grant(ServerPlayerEntity player, List<RewardDefinition> rewards) {
        List<String> descriptions = new ArrayList<>();
        for (RewardDefinition reward : rewards) {
            switch (reward.type) {
                case ITEM -> {
                    Identifier id = Identifier.of(reward.item);
                    Item item = Registries.ITEM.get(id);
                    int remaining = reward.count;
                    while (remaining > 0) {
                        int stackSize = Math.min(remaining, item.getMaxCount());
                        player.getInventory().offerOrDrop(new ItemStack(item, stackSize));
                        remaining -= stackSize;
                    }
                    descriptions.add(reward.item + " x" + reward.count);
                }
                case XP -> {
                    player.addExperience(reward.amount);
                    descriptions.add("经验值 x" + reward.amount);
                }
            }
        }
        DailyBountyMod.LOGGER.info("Granted bounty rewards to {}: {}",
                player.getGameProfile().getName(), String.join(", ", descriptions));
        return descriptions;
    }
}
