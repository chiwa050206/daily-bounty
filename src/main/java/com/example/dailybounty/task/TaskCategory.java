package com.example.dailybounty.task;

import com.google.gson.annotations.SerializedName;

/**
 * Display and selection category for schema v3 tasks.
 */
public enum TaskCategory {
    @SerializedName("combat")
    COMBAT("战斗"),
    @SerializedName("mining")
    MINING("采集"),
    @SerializedName("farming")
    FARMING("农业"),
    @SerializedName("fishing")
    FISHING("钓鱼"),
    @SerializedName("exploration")
    EXPLORATION("探索"),
    @SerializedName("submit")
    SUBMIT("上交"),
    @SerializedName("trade")
    TRADE("交易"),
    @SerializedName("challenge")
    CHALLENGE("挑战"),
    @SerializedName("long_term")
    LONG_TERM("长期"),
    @SerializedName("flex")
    FLEX("通用");

    private final String displayName;

    TaskCategory(String displayName) {
        this.displayName = displayName;
    }

    public String displayName() {
        return displayName;
    }

    public static TaskCategory infer(TaskType type) {
        return switch (type) {
            case KILL_ENTITY -> COMBAT;
            case MINE_BLOCK -> MINING;
            case HARVEST_CROP -> FARMING;
            case SUBMIT_ITEM -> SUBMIT;
            case FISHING -> FISHING;
            case EXPLORE_BIOME -> EXPLORATION;
            case VILLAGER_TRADE -> TRADE;
            case COLLECT_ITEM, CRAFT_ITEM -> FLEX;
        };
    }
}
