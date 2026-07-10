package com.example.dailybounty.data;

import net.minecraft.nbt.NbtCompound;

/**
 * Compact snapshot of one successfully claimed bounty.
 *
 * <p>Only display data is retained; complete task and reward objects are never
 * copied into player NBT.</p>
 */
public record ClaimHistoryEntry(
        long timestampMillis,
        String taskId,
        String taskTitle,
        String period,
        String taskType,
        String category,
        int reputationGained,
        String rewardSummary,
        String rewardProfile,
        String claimMode,
        String cycleKey) {

    public ClaimHistoryEntry {
        timestampMillis = Math.max(0, timestampMillis);
        taskId = compact(taskId, 128);
        taskTitle = compact(taskTitle, 128);
        period = compact(period, 16);
        taskType = compact(taskType, 48);
        category = compact(category, 32);
        reputationGained = Math.max(0, reputationGained);
        rewardSummary = compact(rewardSummary, 512);
        rewardProfile = compact(rewardProfile, 64);
        claimMode = compact(claimMode, 16);
        cycleKey = compact(cycleKey, 64);
    }

    public NbtCompound toNbt() {
        NbtCompound nbt = new NbtCompound();
        nbt.putLong("Timestamp", timestampMillis);
        nbt.putString("TaskId", taskId);
        nbt.putString("TaskTitle", taskTitle);
        nbt.putString("Period", period);
        nbt.putString("TaskType", taskType);
        nbt.putString("Category", category);
        nbt.putInt("Reputation", reputationGained);
        nbt.putString("RewardSummary", rewardSummary);
        nbt.putString("RewardProfile", rewardProfile);
        nbt.putString("ClaimMode", claimMode);
        nbt.putString("CycleKey", cycleKey);
        return nbt;
    }

    public static ClaimHistoryEntry fromNbt(NbtCompound nbt) {
        return new ClaimHistoryEntry(
                nbt.getLong("Timestamp", 0L),
                nbt.getString("TaskId", ""),
                nbt.getString("TaskTitle", ""),
                nbt.getString("Period", ""),
                nbt.getString("TaskType", ""),
                nbt.getString("Category", ""),
                nbt.getInt("Reputation", 0),
                nbt.getString("RewardSummary", ""),
                nbt.getString("RewardProfile", ""),
                nbt.getString("ClaimMode", ""),
                nbt.getString("CycleKey", ""));
    }

    private static String compact(String value, int maximumLength) {
        String safeValue = value == null ? "" : value;
        return safeValue.length() <= maximumLength
                ? safeValue : safeValue.substring(0, maximumLength);
    }
}
