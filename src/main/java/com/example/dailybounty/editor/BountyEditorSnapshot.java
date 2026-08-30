package com.example.dailybounty.editor;

import com.example.dailybounty.config.RewardDefinition;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.FriendlyByteBuf;

/**
 * Client-facing editable view of schema v3 task pools.
 */
public record BountyEditorSnapshot(
        String configPath,
        int schemaVersion,
        String mode,
        String rewardProfile,
        boolean editable,
        List<String> warnings,
        List<String> rewardPools,
        List<RewardPoolEntry> rewardPoolEntries,
        List<RewardPoolEntry> rootRewardPoolEntries,
        List<RewardPoolEntry> profileRewardPoolEntries,
        List<TargetChoice> entityChoices,
        List<TargetChoice> blockChoices,
        List<TargetChoice> itemChoices,
        List<TargetChoice> biomeChoices,
        List<TaskEntry> dailyTasks,
        List<TaskEntry> weeklyTasks) {
    private static final int MAX_STRING_LENGTH = 4096;
    private static final int MAX_TASKS = 512;
    private static final int MAX_WARNINGS = 64;
    private static final int MAX_REWARD_POOLS = 256;
    private static final int MAX_REWARDS = 32;

    public void write(FriendlyByteBuf buf) {
        writeString(buf, configPath);
        buf.writeVarInt(schemaVersion);
        writeString(buf, mode);
        writeString(buf, rewardProfile);
        buf.writeBoolean(editable);
        writeStrings(buf, warnings, MAX_WARNINGS);
        writeStrings(buf, rewardPools, MAX_REWARD_POOLS);
        writeRewardPools(buf, rewardPoolEntries);
        writeRewardPools(buf, rootRewardPoolEntries);
        writeRewardPools(buf, profileRewardPoolEntries);
        writeChoices(buf, entityChoices);
        writeChoices(buf, blockChoices);
        writeChoices(buf, itemChoices);
        writeChoices(buf, biomeChoices);
        writeTasks(buf, dailyTasks);
        writeTasks(buf, weeklyTasks);
    }

    public static BountyEditorSnapshot read(FriendlyByteBuf buf) {
        return new BountyEditorSnapshot(
                readString(buf),
                buf.readVarInt(),
                readString(buf),
                readString(buf),
                buf.readBoolean(),
                readStrings(buf, MAX_WARNINGS),
                readStrings(buf, MAX_REWARD_POOLS),
                readRewardPools(buf),
                readRewardPools(buf),
                readRewardPools(buf),
                readChoices(buf),
                readChoices(buf),
                readChoices(buf),
                readChoices(buf),
                readTasks(buf),
                readTasks(buf));
    }

    private static void writeChoices(FriendlyByteBuf buf, List<TargetChoice> choices) {
        List<TargetChoice> safeChoices = choices == null ? List.of() : choices;
        buf.writeVarInt(Math.min(MAX_REWARD_POOLS * 64, safeChoices.size()));
        for (int index = 0; index < safeChoices.size()
                && index < MAX_REWARD_POOLS * 64; index++) {
            safeChoices.get(index).write(buf);
        }
    }

    private static List<TargetChoice> readChoices(FriendlyByteBuf buf) {
        int count = Math.min(MAX_REWARD_POOLS * 64, Math.max(0, buf.readVarInt()));
        List<TargetChoice> choices = new ArrayList<>(count);
        for (int index = 0; index < count; index++) {
            choices.add(TargetChoice.read(buf));
        }
        return choices;
    }

    private static void writeRewardPools(
            FriendlyByteBuf buf, List<RewardPoolEntry> pools) {
        List<RewardPoolEntry> safePools = pools == null ? List.of() : pools;
        buf.writeVarInt(Math.min(MAX_REWARD_POOLS, safePools.size()));
        for (int index = 0; index < safePools.size() && index < MAX_REWARD_POOLS; index++) {
            safePools.get(index).write(buf);
        }
    }

    private static List<RewardPoolEntry> readRewardPools(FriendlyByteBuf buf) {
        int count = Math.min(MAX_REWARD_POOLS, Math.max(0, buf.readVarInt()));
        List<RewardPoolEntry> pools = new ArrayList<>(count);
        for (int index = 0; index < count; index++) {
            pools.add(RewardPoolEntry.read(buf));
        }
        return pools;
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

    private static void writeRewards(FriendlyByteBuf buf, List<RewardEntry> rewards) {
        List<RewardEntry> safeRewards = rewards == null ? List.of() : rewards;
        buf.writeVarInt(Math.min(MAX_REWARDS, safeRewards.size()));
        for (int index = 0; index < safeRewards.size() && index < MAX_REWARDS; index++) {
            safeRewards.get(index).write(buf);
        }
    }

    private static List<RewardEntry> readRewards(FriendlyByteBuf buf) {
        int count = Math.min(MAX_REWARDS, Math.max(0, buf.readVarInt()));
        List<RewardEntry> rewards = new ArrayList<>(count);
        for (int index = 0; index < count; index++) {
            rewards.add(RewardEntry.read(buf));
        }
        return rewards;
    }

    private static void writeStrings(FriendlyByteBuf buf, List<String> values, int maxCount) {
        List<String> safeValues = values == null ? List.of() : values;
        buf.writeVarInt(Math.min(maxCount, safeValues.size()));
        for (int index = 0; index < safeValues.size() && index < maxCount; index++) {
            writeString(buf, safeValues.get(index));
        }
    }

    private static List<String> readStrings(FriendlyByteBuf buf, int maxCount) {
        int count = Math.min(maxCount, Math.max(0, buf.readVarInt()));
        List<String> values = new ArrayList<>(count);
        for (int index = 0; index < count; index++) {
            values.add(readString(buf));
        }
        return values;
    }

    private static void writeString(FriendlyByteBuf buf, String value) {
        buf.writeUtf(value == null ? "" : value, MAX_STRING_LENGTH);
    }

    private static String readString(FriendlyByteBuf buf) {
        return buf.readUtf(MAX_STRING_LENGTH);
    }

    public record TaskEntry(
            String id,
            String title,
            String description,
            String type,
            String category,
            String target,
            int amount,
            String rewardPool,
            String reputation,
            List<RewardEntry> directRewards) {
        public void write(FriendlyByteBuf buf) {
            writeString(buf, id);
            writeString(buf, title);
            writeString(buf, description);
            writeString(buf, type);
            writeString(buf, category);
            writeString(buf, target);
            buf.writeVarInt(amount);
            writeString(buf, rewardPool);
            writeString(buf, reputation);
            writeRewards(buf, directRewards);
        }

        public static TaskEntry read(FriendlyByteBuf buf) {
            return new TaskEntry(
                    readString(buf),
                    readString(buf),
                    readString(buf),
                    readString(buf),
                    readString(buf),
                    readString(buf),
                    buf.readVarInt(),
                    readString(buf),
                    readString(buf),
                    readRewards(buf));
        }

        public boolean hasDirectRewards() {
            return directRewards != null && !directRewards.isEmpty();
        }
    }

    public record RewardPoolEntry(
            String name,
            List<RewardEntry> rewards,
            String source,
            boolean editable) {
        public void write(FriendlyByteBuf buf) {
            writeString(buf, name);
            writeRewards(buf, rewards);
            writeString(buf, source);
            buf.writeBoolean(editable);
        }

        public static RewardPoolEntry read(FriendlyByteBuf buf) {
            return new RewardPoolEntry(
                    readString(buf), readRewards(buf), readString(buf), buf.readBoolean());
        }
    }

    public record TargetChoice(String id, String displayName, String namespace) {
        public void write(FriendlyByteBuf buf) {
            writeString(buf, id);
            writeString(buf, displayName);
            writeString(buf, namespace);
        }

        public static TargetChoice read(FriendlyByteBuf buf) {
            return new TargetChoice(readString(buf), readString(buf), readString(buf));
        }
    }

    public record RewardEntry(String type, String item, int count, int amount) {
        public void write(FriendlyByteBuf buf) {
            writeString(buf, type);
            writeString(buf, item);
            buf.writeVarInt(count);
            buf.writeVarInt(amount);
        }

        public static RewardEntry read(FriendlyByteBuf buf) {
            return new RewardEntry(
                    readString(buf),
                    readString(buf),
                    buf.readVarInt(),
                    buf.readVarInt());
        }

        public RewardDefinition toDefinition() {
            if ("xp".equals(type)) {
                return RewardDefinition.xp(amount);
            }
            return RewardDefinition.item(item, count);
        }
    }
}
