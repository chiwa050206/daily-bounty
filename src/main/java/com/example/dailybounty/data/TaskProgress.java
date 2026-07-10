package com.example.dailybounty.data;

import net.minecraft.nbt.NbtCompound;

/**
 * Mutable progress for one task in the current refresh period.
 */
public final class TaskProgress {
    private final String taskId;
    private int progress;
    private boolean completed;
    private boolean claimed;
    private int lastNotifiedMilestone;

    public TaskProgress(String taskId) {
        this.taskId = taskId;
    }

    private TaskProgress(String taskId, int progress, boolean completed, boolean claimed,
                         int lastNotifiedMilestone) {
        this.taskId = taskId;
        this.progress = Math.max(0, progress);
        this.completed = completed;
        this.claimed = claimed;
        this.lastNotifiedMilestone = Math.max(0, lastNotifiedMilestone);
    }

    public String getTaskId() {
        return taskId;
    }

    public int getProgress() {
        return progress;
    }

    public boolean isCompleted() {
        return completed;
    }

    public boolean isClaimed() {
        return claimed;
    }

    public int getLastNotifiedMilestone() {
        return lastNotifiedMilestone;
    }

    /**
     * Adds progress without allowing integer overflow or progress beyond the
     * configured target amount.
     *
     * @return true only when this call completes the task
     */
    public boolean add(int delta, int requiredAmount) {
        if (delta <= 0 || completed || claimed) {
            return false;
        }
        long next = (long) progress + delta;
        progress = (int) Math.min(requiredAmount, next);
        if (progress >= requiredAmount) {
            completed = true;
            return true;
        }
        return false;
    }

    public void reconcile(int requiredAmount) {
        progress = Math.min(progress, requiredAmount);
        if (progress >= requiredAmount) {
            completed = true;
        }
    }

    public void markClaimed() {
        claimed = true;
    }

    public void setLastNotifiedMilestone(int milestone) {
        lastNotifiedMilestone = milestone;
    }

    NbtCompound toNbt() {
        NbtCompound nbt = new NbtCompound();
        nbt.putString("TaskId", taskId);
        nbt.putInt("Progress", progress);
        nbt.putBoolean("Completed", completed);
        nbt.putBoolean("Claimed", claimed);
        nbt.putInt("LastNotifiedMilestone", lastNotifiedMilestone);
        return nbt;
    }

    static TaskProgress fromNbt(NbtCompound nbt) {
        return new TaskProgress(
                nbt.getString("TaskId", ""),
                nbt.getInt("Progress", 0),
                nbt.getBoolean("Completed", false),
                nbt.getBoolean("Claimed", false),
                nbt.getInt("LastNotifiedMilestone", 0)
        );
    }
}
