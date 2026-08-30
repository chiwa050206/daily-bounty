package com.example.dailybounty.gui;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.FriendlyByteBuf;

/**
 * Compact client-facing data for the custom bounty panel.
 *
 * <p>This deliberately stores display-ready strings and small numbers instead
 * of full task/config objects, so the custom Screen stays a presentation layer
 * and the server remains authoritative for claim/submit/notify actions.</p>
 */
public record BountyGuiSnapshot(
        String playerName,
        String rankTitle,
        long reputationTotal,
        String nextRankTitle,
        long nextRankRemaining,
        boolean highestRank,
        int dailyCompleted,
        int dailyTotal,
        int weeklyCompleted,
        int weeklyTotal,
        int claimable,
        boolean notifyEnabled,
        long totalCompleted,
        long dailyCompletedTotal,
        long weeklyCompletedTotal,
        long challengeCompletedTotal,
        String favoriteCategory,
        String rewardProfile,
        List<TaskEntry> dailyTasks,
        List<TaskEntry> weeklyTasks,
        List<HistoryEntry> history) {
    private static final int MAX_STRING_LENGTH = 2048;
    private static final int MAX_TASKS = 64;
    private static final int MAX_HISTORY = 50;

    public void write(FriendlyByteBuf buf) {
        writeString(buf, playerName);
        writeString(buf, rankTitle);
        buf.writeLong(reputationTotal);
        writeString(buf, nextRankTitle);
        buf.writeLong(nextRankRemaining);
        buf.writeBoolean(highestRank);
        buf.writeVarInt(dailyCompleted);
        buf.writeVarInt(dailyTotal);
        buf.writeVarInt(weeklyCompleted);
        buf.writeVarInt(weeklyTotal);
        buf.writeVarInt(claimable);
        buf.writeBoolean(notifyEnabled);
        buf.writeLong(totalCompleted);
        buf.writeLong(dailyCompletedTotal);
        buf.writeLong(weeklyCompletedTotal);
        buf.writeLong(challengeCompletedTotal);
        writeString(buf, favoriteCategory);
        writeString(buf, rewardProfile);
        writeTasks(buf, dailyTasks);
        writeTasks(buf, weeklyTasks);
        writeHistory(buf, history);
    }

    public static BountyGuiSnapshot read(FriendlyByteBuf buf) {
        return new BountyGuiSnapshot(
                readString(buf),
                readString(buf),
                buf.readLong(),
                readString(buf),
                buf.readLong(),
                buf.readBoolean(),
                buf.readVarInt(),
                buf.readVarInt(),
                buf.readVarInt(),
                buf.readVarInt(),
                buf.readVarInt(),
                buf.readBoolean(),
                buf.readLong(),
                buf.readLong(),
                buf.readLong(),
                buf.readLong(),
                readString(buf),
                readString(buf),
                readTasks(buf),
                readTasks(buf),
                readHistory(buf));
    }

    private static void writeTasks(FriendlyByteBuf buf, List<TaskEntry> tasks) {
        List<TaskEntry> safeTasks = tasks == null ? List.of() : tasks;
        buf.writeVarInt(Math.min(MAX_TASKS, safeTasks.size()));
        for (int index = 0; index < safeTasks.size() && index < MAX_TASKS; index++) {
            safeTasks.get(index).write(buf);
        }
    }

    private static List<TaskEntry> readTasks(FriendlyByteBuf buf) {
        int count = Math.min(MAX_TASKS, Math.max(0, buf.readVarInt()));
        List<TaskEntry> tasks = new ArrayList<>(count);
        for (int index = 0; index < count; index++) {
            tasks.add(TaskEntry.read(buf));
        }
        return tasks;
    }

    private static void writeHistory(FriendlyByteBuf buf, List<HistoryEntry> history) {
        List<HistoryEntry> safeHistory = history == null ? List.of() : history;
        buf.writeVarInt(Math.min(MAX_HISTORY, safeHistory.size()));
        for (int index = 0; index < safeHistory.size() && index < MAX_HISTORY; index++) {
            safeHistory.get(index).write(buf);
        }
    }

    private static List<HistoryEntry> readHistory(FriendlyByteBuf buf) {
        int count = Math.min(MAX_HISTORY, Math.max(0, buf.readVarInt()));
        List<HistoryEntry> history = new ArrayList<>(count);
        for (int index = 0; index < count; index++) {
            history.add(HistoryEntry.read(buf));
        }
        return history;
    }

    private static void writeString(FriendlyByteBuf buf, String value) {
        buf.writeUtf(value == null ? "" : value, MAX_STRING_LENGTH);
    }

    private static String readString(FriendlyByteBuf buf) {
        return buf.readUtf(MAX_STRING_LENGTH);
    }

    public record TaskEntry(
            String period,
            String id,
            String title,
            String goal,
            String description,
            String category,
            String categoryKey,
            String typeName,
            String typeKey,
            String target,
            int amount,
            int current,
            String status,
            boolean completed,
            boolean claimed,
            int reputation,
            String rewardSummary,
            String rewardSource) {
        private void write(FriendlyByteBuf buf) {
            writeString(buf, period);
            writeString(buf, id);
            writeString(buf, title);
            writeString(buf, goal);
            writeString(buf, description);
            writeString(buf, category);
            writeString(buf, categoryKey);
            writeString(buf, typeName);
            writeString(buf, typeKey);
            writeString(buf, target);
            buf.writeVarInt(amount);
            buf.writeVarInt(current);
            writeString(buf, status);
            buf.writeBoolean(completed);
            buf.writeBoolean(claimed);
            buf.writeVarInt(reputation);
            writeString(buf, rewardSummary);
            writeString(buf, rewardSource);
        }

        private static TaskEntry read(FriendlyByteBuf buf) {
            return new TaskEntry(
                    readString(buf),
                    readString(buf),
                    readString(buf),
                    readString(buf),
                    readString(buf),
                    readString(buf),
                    readString(buf),
                    readString(buf),
                    readString(buf),
                    readString(buf),
                    buf.readVarInt(),
                    buf.readVarInt(),
                    readString(buf),
                    buf.readBoolean(),
                    buf.readBoolean(),
                    buf.readVarInt(),
                    readString(buf),
                    readString(buf));
        }

        public boolean claimable() {
            return completed && !claimed;
        }

        public boolean unfinished() {
            return !completed && !claimed;
        }
    }

    public record HistoryEntry(
            String time,
            String title,
            String period,
            String category,
            long reputation,
            String rewardSummary) {
        private void write(FriendlyByteBuf buf) {
            writeString(buf, time);
            writeString(buf, title);
            writeString(buf, period);
            writeString(buf, category);
            buf.writeLong(reputation);
            writeString(buf, rewardSummary);
        }

        private static HistoryEntry read(FriendlyByteBuf buf) {
            return new HistoryEntry(
                    readString(buf),
                    readString(buf),
                    readString(buf),
                    readString(buf),
                    buf.readLong(),
                    readString(buf));
        }
    }
}
