package com.example.dailybounty.editor;

import com.example.dailybounty.config.BountyConfig;
import com.example.dailybounty.config.RewardDefinition;
import com.example.dailybounty.config.RewardPoolDefinition;
import com.example.dailybounty.config.RewardProfileDefinition;
import com.example.dailybounty.config.TaskDefinition;
import com.example.dailybounty.task.TaskCategory;
import com.example.dailybounty.task.TaskType;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

/**
 * Builds editor snapshots from the authoritative loaded config.
 */
public final class BountyEditorSnapshotBuilder {
    private BountyEditorSnapshotBuilder() {
    }

    public static BountyEditorSnapshot build(BountyConfig config) {
        return build(config, null);
    }

    public static BountyEditorSnapshot build(
            BountyConfig config, RegistryAccess registryManager) {
        boolean editable = config.getSchemaVersion() != null
                && config.getSchemaVersion() >= BountyConfig.CURRENT_SCHEMA_VERSION
                && config.isCategoryPoolMode();
        List<String> warnings = new ArrayList<>();
        if (!editable) {
            warnings.add("当前配置不是 schema v3。请先迁移到 schema v3 后再使用游戏内编辑器。");
        }
        warnings.addAll(rewardPoolWarnings(config, config.dailyPool, "dailyPool"));
        warnings.addAll(rewardPoolWarnings(config, config.weeklyPool, "weeklyPool"));
        return new BountyEditorSnapshot(
                BountyConfig.getPath().toAbsolutePath().toString(),
                config.getSchemaVersion() == null ? 0 : config.getSchemaVersion(),
                config.getMode(),
                config.getRewardProfile(),
                editable,
                warnings,
                rewardPoolNames(config),
                rewardPoolEntries(config),
                rootRewardPoolEntries(config),
                profileRewardPoolEntries(config),
                entityChoices(),
                blockChoices(),
                itemChoices(),
                biomeChoices(registryManager),
                toEntries(config.dailyPool),
                toEntries(config.weeklyPool));
    }

    private static List<BountyEditorSnapshot.TargetChoice> entityChoices() {
        List<BountyEditorSnapshot.TargetChoice> choices = new ArrayList<>();
        for (Identifier id : BuiltInRegistries.ENTITY_TYPE.keySet()) {
            EntityType<?> entityType = BuiltInRegistries.ENTITY_TYPE.getValue(id);
            if (EntityTypes.PLAYER.equals(entityType)) {
                continue;
            }
            choices.add(choice(id, entityType.getDescription().getString()));
        }
        return sortedChoices(choices);
    }

    private static List<BountyEditorSnapshot.TargetChoice> blockChoices() {
        List<BountyEditorSnapshot.TargetChoice> choices = new ArrayList<>();
        for (Identifier id : BuiltInRegistries.BLOCK.keySet()) {
            Block block = BuiltInRegistries.BLOCK.getValue(id);
            if (Blocks.AIR.equals(block)) {
                continue;
            }
            choices.add(choice(id, block.getName().getString()));
        }
        return sortedChoices(choices);
    }

    private static List<BountyEditorSnapshot.TargetChoice> itemChoices() {
        List<BountyEditorSnapshot.TargetChoice> choices = new ArrayList<>();
        for (Identifier id : BuiltInRegistries.ITEM.keySet()) {
            Item item = BuiltInRegistries.ITEM.getValue(id);
            choices.add(choice(id, item.getName(item.getDefaultInstance()).getString()));
        }
        return sortedChoices(choices);
    }

    private static List<BountyEditorSnapshot.TargetChoice> biomeChoices(
            RegistryAccess registryManager) {
        if (registryManager == null) {
            return List.of();
        }
        Registry<Biome> registry = registryManager.lookupOrThrow(Registries.BIOME);
        List<BountyEditorSnapshot.TargetChoice> choices = new ArrayList<>();
        for (Identifier id : registry.keySet()) {
            choices.add(choice(id, readableName(id)));
        }
        return sortedChoices(choices);
    }

    private static BountyEditorSnapshot.TargetChoice choice(
            Identifier id, String displayName) {
        return new BountyEditorSnapshot.TargetChoice(
                id.toString(),
                displayName == null || displayName.isBlank() ? readableName(id) : displayName,
                id.getNamespace());
    }

    private static List<BountyEditorSnapshot.TargetChoice> sortedChoices(
            List<BountyEditorSnapshot.TargetChoice> choices) {
        choices.sort(Comparator.comparing(BountyEditorSnapshot.TargetChoice::id));
        return choices;
    }

    private static String readableName(Identifier id) {
        String value = id.getPath().replace('_', ' ');
        return value.isBlank() ? id.toString() : value;
    }

    private static List<String> rewardPoolNames(BountyConfig config) {
        Set<String> names = new LinkedHashSet<>();
        if (config.rewardPools != null) {
            names.addAll(config.rewardPools.keySet());
        }
        RewardProfileDefinition profile = config.rewardProfiles == null
                ? null : config.rewardProfiles.get(config.getRewardProfile());
        if (profile != null && profile.rewardPools != null) {
            names.addAll(profile.rewardPools.keySet());
        }
        return names.stream()
                .sorted(Comparator.naturalOrder())
                .toList();
    }

    private static List<BountyEditorSnapshot.RewardPoolEntry> rewardPoolEntries(
            BountyConfig config) {
        List<BountyEditorSnapshot.RewardPoolEntry> entries = new ArrayList<>();
        for (String name : rewardPoolNames(config)) {
            boolean profile = activeProfilePool(config, name) != null;
            entries.add(new BountyEditorSnapshot.RewardPoolEntry(
                    name,
                    rewardEntries(resolveRewardPool(config, name)),
                    profile ? "profile" : "root",
                    !profile));
        }
        return entries;
    }

    private static List<BountyEditorSnapshot.RewardPoolEntry> rootRewardPoolEntries(
            BountyConfig config) {
        if (config.rewardPools == null || config.rewardPools.isEmpty()) {
            return List.of();
        }
        List<BountyEditorSnapshot.RewardPoolEntry> entries = new ArrayList<>();
        config.rewardPools.keySet().stream()
                .sorted(Comparator.naturalOrder())
                .forEach(name -> entries.add(new BountyEditorSnapshot.RewardPoolEntry(
                        name,
                        rewardEntries(resolveRootRewardPool(config, name)),
                        "root",
                        true)));
        return entries;
    }

    private static List<BountyEditorSnapshot.RewardPoolEntry> profileRewardPoolEntries(
            BountyConfig config) {
        RewardProfileDefinition profile = config.rewardProfiles == null
                ? null : config.rewardProfiles.get(config.getRewardProfile());
        if (profile == null || profile.rewardPools == null || profile.rewardPools.isEmpty()) {
            return List.of();
        }
        List<BountyEditorSnapshot.RewardPoolEntry> entries = new ArrayList<>();
        profile.rewardPools.keySet().stream()
                .sorted(Comparator.naturalOrder())
                .forEach(name -> entries.add(new BountyEditorSnapshot.RewardPoolEntry(
                        name,
                        rewardEntries(resolveProfileRewardPool(config, name)),
                        "profile",
                        true)));
        return entries;
    }

    private static List<RewardDefinition> resolveRewardPool(
            BountyConfig config, String poolName) {
        RewardPoolDefinition profilePool = activeProfilePool(config, poolName);
        if (profilePool != null && profilePool.rewards != null) {
            return profilePool.rewards;
        }
        return resolveRootRewardPool(config, poolName);
    }

    private static RewardPoolDefinition activeProfilePool(
            BountyConfig config, String poolName) {
        RewardProfileDefinition profile = config.rewardProfiles == null
                ? null : config.rewardProfiles.get(config.getRewardProfile());
        Map<String, RewardPoolDefinition> profilePools =
                profile == null ? null : profile.rewardPools;
        return profilePools == null ? null : profilePools.get(poolName);
    }

    private static List<RewardDefinition> resolveProfileRewardPool(
            BountyConfig config, String poolName) {
        RewardPoolDefinition profilePool = activeProfilePool(config, poolName);
        return profilePool == null || profilePool.rewards == null
                ? List.of() : profilePool.rewards;
    }

    private static List<RewardDefinition> resolveRootRewardPool(
            BountyConfig config, String poolName) {
        RewardPoolDefinition rootPool =
                config.rewardPools == null ? null : config.rewardPools.get(poolName);
        return rootPool == null || rootPool.rewards == null
                ? List.of() : rootPool.rewards;
    }

    private static List<String> rewardPoolWarnings(
            BountyConfig config, List<TaskDefinition> tasks, String section) {
        if (tasks == null || tasks.isEmpty()) {
            return List.of();
        }
        Set<String> pools = new LinkedHashSet<>(rewardPoolNames(config));
        List<String> warnings = new ArrayList<>();
        for (TaskDefinition task : tasks) {
            boolean hasDirectRewards = task.rewards != null && !task.rewards.isEmpty();
            if (!hasDirectRewards
                    && task.rewardPool != null
                    && !task.rewardPool.isBlank()
                    && !pools.contains(task.rewardPool)) {
                warnings.add(section + "." + task.id
                        + " 引用了不存在的 rewardPool：" + task.rewardPool);
            }
        }
        return warnings;
    }

    private static List<BountyEditorSnapshot.TaskEntry> toEntries(
            List<TaskDefinition> tasks) {
        if (tasks == null) {
            return List.of();
        }
        List<BountyEditorSnapshot.TaskEntry> entries = new ArrayList<>();
        for (TaskDefinition task : tasks) {
            entries.add(new BountyEditorSnapshot.TaskEntry(
                    safe(task.id),
                    safe(task.title),
                    safe(task.description),
                    typeName(task.type),
                    categoryName(task.category),
                    safe(task.target),
                    task.amount,
                    safe(task.rewardPool),
                    task.reputation == null ? "" : task.reputation.toString(),
                    rewardEntries(task.rewards)));
        }
        return entries;
    }

    private static List<BountyEditorSnapshot.RewardEntry> rewardEntries(
            List<RewardDefinition> rewards) {
        if (rewards == null || rewards.isEmpty()) {
            return List.of();
        }
        List<BountyEditorSnapshot.RewardEntry> entries = new ArrayList<>();
        for (RewardDefinition reward : rewards) {
            if (reward == null || reward.type == null) {
                continue;
            }
            if (reward.type == RewardDefinition.RewardType.XP) {
                entries.add(new BountyEditorSnapshot.RewardEntry(
                        "xp", "", 0, reward.amount == null ? 0 : reward.amount));
            } else {
                entries.add(new BountyEditorSnapshot.RewardEntry(
                        "item", safe(reward.item),
                        reward.count == null ? 0 : reward.count, 0));
            }
        }
        return entries;
    }

    public static String typeName(TaskType type) {
        if (type == null) {
            return "";
        }
        return switch (type) {
            case KILL_ENTITY -> "kill_entity";
            case MINE_BLOCK -> "mine_block";
            case HARVEST_CROP -> "harvest_crop";
            case SUBMIT_ITEM -> "submit_item";
            case FISHING -> "fishing";
            case EXPLORE_BIOME -> "explore_biome";
            case VILLAGER_TRADE -> "villager_trade";
            case COLLECT_ITEM -> "collect_item";
            case CRAFT_ITEM -> "craft_item";
        };
    }

    public static String categoryName(TaskCategory category) {
        if (category == null) {
            return "";
        }
        return category.name().toLowerCase(Locale.ROOT);
    }

    public static boolean rewardPoolExists(BountyConfig config, String poolName) {
        if (poolName == null || poolName.isBlank()) {
            return true;
        }
        if (config.rewardPools != null && config.rewardPools.containsKey(poolName)) {
            return true;
        }
        RewardProfileDefinition profile = config.rewardProfiles == null
                ? null : config.rewardProfiles.get(config.getRewardProfile());
        Map<String, RewardPoolDefinition> pools =
                profile == null ? null : profile.rewardPools;
        return pools != null && pools.containsKey(poolName);
    }

    private static String safe(String value) {
        return value == null ? "" : value;
    }
}
