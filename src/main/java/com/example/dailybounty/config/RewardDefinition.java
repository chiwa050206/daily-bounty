package com.example.dailybounty.config;

import com.google.gson.annotations.SerializedName;

/**
 * A configurable task reward. Fields unused by the selected reward type are
 * ignored (for example, XP rewards do not use {@code item} or {@code count}).
 */
public final class RewardDefinition {
    public RewardType type;
    public String item;
    public Integer count;
    public Integer amount;

    public RewardDefinition() {
    }

    public static RewardDefinition item(String itemId, int count) {
        RewardDefinition reward = new RewardDefinition();
        reward.type = RewardType.ITEM;
        reward.item = itemId;
        reward.count = count;
        return reward;
    }

    public static RewardDefinition xp(int amount) {
        RewardDefinition reward = new RewardDefinition();
        reward.type = RewardType.XP;
        reward.amount = amount;
        return reward;
    }

    public enum RewardType {
        @SerializedName("item")
        ITEM,
        @SerializedName("xp")
        XP
    }
}
