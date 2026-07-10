package com.example.dailybounty.task;

import com.google.gson.annotations.SerializedName;

/**
 * Events that may advance a bounty. Keeping this enum separate makes adding
 * future event adapters straightforward.
 */
public enum TaskType {
    @SerializedName("kill_entity")
    KILL_ENTITY,
    @SerializedName("mine_block")
    MINE_BLOCK,
    @SerializedName("harvest_crop")
    HARVEST_CROP,
    @SerializedName("submit_item")
    SUBMIT_ITEM,
    @SerializedName("fishing")
    FISHING,
    @SerializedName("explore_biome")
    EXPLORE_BIOME,
    @SerializedName("villager_trade")
    VILLAGER_TRADE,
    /**
     * Experimental in 1.0.0. Not included in the generated default config.
     */
    @SerializedName("collect_item")
    COLLECT_ITEM,
    /**
     * Experimental in 1.0.0. Not included in the generated default config.
     */
    @SerializedName("craft_item")
    CRAFT_ITEM
}
