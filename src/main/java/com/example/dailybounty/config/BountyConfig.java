package com.example.dailybounty.config;

import com.example.dailybounty.DailyBountyMod;
import com.example.dailybounty.task.HarvestCropRules;
import com.example.dailybounty.task.TaskCategory;
import com.example.dailybounty.task.TaskType;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.DayOfWeek;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Loads schema v3 category pools, schema v2 pools and legacy fixed tasks.
 *
 * <p>Existing files are never rewritten during load. Invalid JSON falls back
 * to the built-in schema v3 defaults without crashing the server.</p>
 */
public final class BountyConfig {
    public static final int CURRENT_SCHEMA_VERSION = 3;
    public static final int TASK_POOL_SCHEMA_VERSION = 2;
    public static final String DEFAULT_MODE = "vanilla_balanced";
    public static final String DEFAULT_REWARD_PROFILE = "vanilla_balanced";
    private static final Set<String> SUPPORTED_REWARD_PROFILES = Set.of(
            "vanilla_balanced", "vanilla_plus", "modpack_support");

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path CONFIG_PATH = FabricLoader.getInstance()
            .getConfigDir().resolve(DailyBountyMod.MOD_ID).resolve("tasks.json");

    // Schema v2/v3 fields. A missing schemaVersion deliberately means legacy mode.
    public Integer schemaVersion;
    public String mode;
    public String rewardProfile;
    public SelectionSettings selection;
    public Map<String, RewardProfileDefinition> rewardProfiles = new LinkedHashMap<>();
    public Map<String, RewardPoolDefinition> rewardPools = new LinkedHashMap<>();
    public List<TaskDefinition> dailyPool = new ArrayList<>();
    public List<TaskDefinition> weeklyPool = new ArrayList<>();

    // Legacy schema fields.
    public RefreshSettings settings = new RefreshSettings();
    public List<TaskDefinition> daily = new ArrayList<>();
    public List<TaskDefinition> weekly = new ArrayList<>();

    private transient boolean poolMode;
    private transient boolean categoryPoolMode;
    private transient Set<Identifier> availableBiomeIds;

    public static BountyConfig load() {
        if (Files.notExists(CONFIG_PATH)) {
            BountyConfig defaults = createDefault();
            try {
                defaults.write();
                DailyBountyMod.LOGGER.info("Created schema v3 bounty config at {}", CONFIG_PATH);
            } catch (IOException exception) {
                DailyBountyMod.LOGGER.error(
                        "Could not create default bounty config at {}; defaults will still be used",
                        CONFIG_PATH, exception);
            }
            return defaults;
        }

        try {
            BountyConfig loaded = readValidated(CONFIG_PATH);
            DailyBountyMod.LOGGER.info(
                    "Loaded bounty config in {} mode: {} daily candidates, {} weekly candidates",
                    loaded.poolMode ? "task-pool" : "legacy fixed-task",
                    loaded.getDailyCandidates().size(),
                    loaded.getWeeklyCandidates().size());
            return loaded;
        } catch (Exception exception) {
            DailyBountyMod.LOGGER.error(
                    "Could not load {}. The server will use built-in schema v3 defaults.",
                    CONFIG_PATH, exception);
            return createDefault();
        }
    }

    /**
     * Reads and validates one config path without falling back to defaults.
     * Editor persistence uses this before replacing the live configuration.
     */
    public static BountyConfig readValidated(Path path) throws IOException {
        try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            BountyConfig loaded = GSON.fromJson(reader, BountyConfig.class);
            if (loaded == null) {
                throw new IllegalArgumentException("JSON root must be an object");
            }
            loaded.normalizeAndValidate();
            return loaded;
        }
    }

    public static Path getPath() {
        return CONFIG_PATH;
    }

    /**
     * Biomes are data-driven in 1.21.1, so their exact IDs can only be
     * validated after the server's dynamic registries are available.
     */
    public void bindRuntimeRegistries(RegistryAccess registryManager) {
        availableBiomeIds = Set.copyOf(
                registryManager.lookupOrThrow(Registries.BIOME).keySet());
        dailyPool = filterUnavailableBiomeTasks(dailyPool, "dailyPool");
        weeklyPool = filterUnavailableBiomeTasks(weeklyPool, "weeklyPool");
        daily = filterUnavailableBiomeTasks(daily, "daily");
        weekly = filterUnavailableBiomeTasks(weekly, "weekly");
    }

    public boolean isPoolMode() {
        return poolMode;
    }

    public boolean isCategoryPoolMode() {
        return categoryPoolMode;
    }

    public Integer getSchemaVersion() {
        return schemaVersion;
    }

    public String getMode() {
        return mode == null || mode.isBlank() ? DEFAULT_MODE : mode;
    }

    public String getRewardProfile() {
        return rewardProfile == null || rewardProfile.isBlank()
                ? DEFAULT_REWARD_PROFILE : rewardProfile;
    }

    public int getDailySelectionCount() {
        return selection == null ? 5 : selection.dailyCount;
    }

    public int getWeeklySelectionCount() {
        return selection == null ? 2 : selection.weeklyCount;
    }

    public List<CategorySlot> getDailySlots() {
        return selection == null || selection.dailySlots == null
                ? List.of() : List.copyOf(selection.dailySlots);
    }

    public List<CategorySlot> getWeeklySlots() {
        return selection == null || selection.weeklySlots == null
                ? List.of() : List.copyOf(selection.weeklySlots);
    }

    public String getConfigTypeName() {
        if (categoryPoolMode) {
            return "v3 分类任务池";
        }
        return poolMode ? "v2 任务池" : "legacy fixed";
    }

    public List<TaskDefinition> getDailyCandidates() {
        return poolMode ? dailyPool : daily;
    }

    public List<TaskDefinition> getWeeklyCandidates() {
        return poolMode ? weeklyPool : weekly;
    }

    public List<TaskDefinition> getSelectableDailyCandidates(boolean logWarnings) {
        return getSelectableCandidates(true, logWarnings);
    }

    public List<TaskDefinition> getSelectableWeeklyCandidates(boolean logWarnings) {
        return getSelectableCandidates(false, logWarnings);
    }

    public List<TaskDefinition> allTasks() {
        List<TaskDefinition> result = new ArrayList<>(
                getDailyCandidates().size() + getWeeklyCandidates().size());
        result.addAll(getDailyCandidates());
        result.addAll(getWeeklyCandidates());
        return result;
    }

    public TaskDefinition findTask(String taskId) {
        return allTasks().stream()
                .filter(task -> task.id.equals(taskId))
                .findFirst()
                .orElse(null);
    }

    /**
     * Resolves direct rewards first, then the active v3 profile override,
     * then the root rewardPools fallback used by v2 and legacy configs.
     */
    public List<RewardDefinition> resolveRewards(TaskDefinition task) {
        if (task.rewards != null && !task.rewards.isEmpty()) {
            return task.rewards;
        }
        if (categoryPoolMode) {
            RewardProfileDefinition profile = rewardProfiles.get(getRewardProfile());
            if (profile != null && profile.rewardPools != null) {
                RewardPoolDefinition override = profile.rewardPools.get(task.rewardPool);
                if (override != null && override.rewards != null
                        && !override.rewards.isEmpty()) {
                    return override.rewards;
                }
            }
        }
        RewardPoolDefinition pool = rewardPools.get(task.rewardPool);
        return pool == null || pool.rewards == null ? List.of() : pool.rewards;
    }

    /**
     * Runtime validation is performed after server registries and tags exist.
     */
    public boolean isTaskRuntimeValid(TaskDefinition task, boolean logWarning) {
        boolean targetValid = isTargetAvailable(task);
        boolean rewardsValid = areRewardsAvailable(resolveRewards(task));
        if (logWarning && !targetValid) {
            DailyBountyMod.LOGGER.warn(
                    "Task {} is not selectable because target {} does not exist",
                    task.id, task.target);
        }
        if (logWarning && !rewardsValid) {
            DailyBountyMod.LOGGER.warn(
                    "Task {} is not selectable because its reward pool contains an unavailable item",
                    task.id);
        }
        return targetValid && rewardsValid;
    }

    private List<TaskDefinition> getSelectableCandidates(boolean dailyPeriod, boolean logWarnings) {
        List<TaskDefinition> candidates = dailyPeriod
                ? getDailyCandidates() : getWeeklyCandidates();
        if (!poolMode) {
            return candidates;
        }
        List<TaskDefinition> valid = candidates.stream()
                .filter(task -> isTaskRuntimeValid(task, logWarnings))
                .toList();
        if (!valid.isEmpty()) {
            return valid;
        }
        if (candidates.isEmpty()) {
            return List.of();
        }
        if (logWarnings) {
            DailyBountyMod.LOGGER.warn(
                    "No runtime-valid {} task-pool candidates remain; showing no tasks",
                    dailyPeriod ? "daily" : "weekly");
        }
        return List.of();
    }

    private void write() throws IOException {
        Files.createDirectories(CONFIG_PATH.getParent());
        try (Writer writer = Files.newBufferedWriter(CONFIG_PATH, StandardCharsets.UTF_8)) {
            GSON.toJson(this, writer);
        }
    }

    private void normalizeAndValidate() {
        if (settings == null) {
            settings = new RefreshSettings();
        }
        settings.validate();
        if (daily == null) {
            daily = new ArrayList<>();
        }
        if (weekly == null) {
            weekly = new ArrayList<>();
        }
        if (dailyPool == null) {
            dailyPool = new ArrayList<>();
        }
        if (weeklyPool == null) {
            weeklyPool = new ArrayList<>();
        }
        if (rewardPools == null) {
            rewardPools = new LinkedHashMap<>();
        }
        if (rewardProfiles == null) {
            rewardProfiles = new LinkedHashMap<>();
        }

        poolMode = schemaVersion != null
                && schemaVersion >= TASK_POOL_SCHEMA_VERSION;
        categoryPoolMode = schemaVersion != null
                && schemaVersion >= CURRENT_SCHEMA_VERSION;
        if (poolMode) {
            if (!daily.isEmpty() || !weekly.isEmpty()) {
                DailyBountyMod.LOGGER.warn(
                        "Both task pools and legacy daily/weekly tasks are present. "
                                + "dailyPool/weeklyPool take precedence; legacy arrays are ignored.");
            }
            if (mode == null || mode.isBlank()) {
                mode = DEFAULT_MODE;
            }
            if (selection == null) {
                selection = new SelectionSettings();
                if (categoryPoolMode) {
                    selection.dailyCount = 6;
                    selection.weeklyCount = 3;
                }
            }
            validateSelection();
            rewardPools = sanitizeRewardPools(rewardPools);
            if (categoryPoolMode) {
                normalizeRewardProfiles();
                validateCategorySlots();
            }
            Set<String> ids = new HashSet<>();
            dailyPool = sanitizeTasks(dailyPool, "dailyPool", ids, true);
            weeklyPool = sanitizeTasks(weeklyPool, "weeklyPool", ids, true);
        } else {
            if (!dailyPool.isEmpty() || !weeklyPool.isEmpty()) {
                DailyBountyMod.LOGGER.warn(
                        "Config has no schemaVersion 2, so dailyPool/weeklyPool are ignored "
                                + "and legacy daily/weekly fixed tasks are used.");
            }
            mode = mode == null || mode.isBlank() ? "legacy_fixed" : mode;
            rewardPools = sanitizeRewardPools(rewardPools);
            Set<String> ids = new HashSet<>();
            daily = sanitizeTasks(daily, "daily", ids, true);
            weekly = sanitizeTasks(weekly, "weekly", ids, true);
            if (daily.isEmpty() && weekly.isEmpty()) {
                throw new IllegalArgumentException("Legacy config contains no valid tasks");
            }
        }
    }

    private void validateSelection() {
        if (selection.dailyCount < 1 || selection.dailyCount > 10) {
            DailyBountyMod.LOGGER.warn(
                    "selection.dailyCount {} is outside 1..10; using {}",
                    selection.dailyCount, categoryPoolMode ? 6 : 5);
            selection.dailyCount = categoryPoolMode ? 6 : 5;
        }
        if (selection.weeklyCount < 1 || selection.weeklyCount > 5) {
            DailyBountyMod.LOGGER.warn(
                    "selection.weeklyCount {} is outside 1..5; using {}",
                    selection.weeklyCount, categoryPoolMode ? 3 : 2);
            selection.weeklyCount = categoryPoolMode ? 3 : 2;
        }
    }

    private void normalizeRewardProfiles() {
        Map<String, RewardProfileDefinition> valid = new LinkedHashMap<>();
        for (Map.Entry<String, RewardProfileDefinition> entry
                : rewardProfiles.entrySet()) {
            String name = entry.getKey();
            RewardProfileDefinition profile = entry.getValue();
            if (!SUPPORTED_REWARD_PROFILES.contains(name) || profile == null) {
                DailyBountyMod.LOGGER.warn(
                        "Ignoring unsupported rewardProfile '{}'", name);
                continue;
            }
            if (profile.rewardPools == null) {
                profile.rewardPools = new LinkedHashMap<>();
            }
            profile.rewardPools = sanitizeRewardPools(profile.rewardPools);
            valid.put(name, profile);
        }
        rewardProfiles = valid;

        if (rewardProfile == null || rewardProfile.isBlank()) {
            rewardProfile = DEFAULT_REWARD_PROFILE;
        }
        if (!SUPPORTED_REWARD_PROFILES.contains(rewardProfile)
                || !rewardProfiles.containsKey(rewardProfile)) {
            DailyBountyMod.LOGGER.warn(
                    "rewardProfile '{}' is unavailable; using '{}'",
                    rewardProfile, DEFAULT_REWARD_PROFILE);
            rewardProfile = DEFAULT_REWARD_PROFILE;
        }
        rewardProfiles.putIfAbsent(
                DEFAULT_REWARD_PROFILE, new RewardProfileDefinition());
    }

    private void validateCategorySlots() {
        selection.dailySlots = sanitizeSlots(
                selection.dailySlots, defaultDailySlots(), "selection.dailySlots");
        selection.weeklySlots = sanitizeSlots(
                selection.weeklySlots, defaultWeeklySlots(), "selection.weeklySlots");
    }

    private static List<CategorySlot> sanitizeSlots(
            List<CategorySlot> input,
            List<CategorySlot> defaults,
            String location) {
        if (input == null || input.isEmpty()) {
            return new ArrayList<>(defaults);
        }
        List<CategorySlot> valid = new ArrayList<>();
        for (int index = 0; index < input.size(); index++) {
            CategorySlot slot = input.get(index);
            if (slot == null || slot.category == null || slot.count <= 0) {
                DailyBountyMod.LOGGER.warn(
                        "Ignoring invalid category slot {}[{}]", location, index);
                continue;
            }
            valid.add(slot);
        }
        if (valid.isEmpty()) {
            DailyBountyMod.LOGGER.warn(
                    "{} contains no valid slots; using defaults", location);
            return new ArrayList<>(defaults);
        }
        return valid;
    }

    private static Map<String, RewardPoolDefinition> sanitizeRewardPools(
            Map<String, RewardPoolDefinition> input) {
        Map<String, RewardPoolDefinition> valid = new LinkedHashMap<>();
        for (Map.Entry<String, RewardPoolDefinition> entry : input.entrySet()) {
            String name = entry.getKey();
            RewardPoolDefinition pool = entry.getValue();
            if (name == null || name.isBlank() || pool == null
                    || pool.rewards == null || pool.rewards.isEmpty()) {
                DailyBountyMod.LOGGER.warn("Ignoring invalid or empty rewardPool '{}'", name);
                continue;
            }
            if (!validateRewardList(pool.rewards, "rewardPools." + name)) {
                DailyBountyMod.LOGGER.warn(
                        "rewardPool '{}' is invalid and tasks referencing it will be skipped",
                        name);
                continue;
            }
            valid.put(name, pool);
        }
        return valid;
    }

    private List<TaskDefinition> sanitizeTasks(
            List<TaskDefinition> tasks, String section, Set<String> ids, boolean allowPools) {
        List<TaskDefinition> valid = new ArrayList<>();
        for (int index = 0; index < tasks.size(); index++) {
            TaskDefinition task = tasks.get(index);
            String location = section + "[" + index + "]";
            try {
                validateTaskCore(task, location);
                task.categoryExplicit = task.category != null;
                if (task.reputation != null && task.reputation < 0) {
                    DailyBountyMod.LOGGER.warn(
                            "Task {} has invalid reputation {}; using the default rule",
                            task.id, task.reputation);
                    task.reputation = null;
                }
                if (task.category == null) {
                    task.category = TaskCategory.infer(task.type);
                    if (categoryPoolMode) {
                        DailyBountyMod.LOGGER.warn(
                                "Task {} has no category; inferred {}",
                                task.id, task.category.name().toLowerCase(Locale.ROOT));
                    }
                }
                if (ids.contains(task.id)) {
                    throw new IllegalArgumentException("duplicate task id " + task.id);
                }

                boolean hasDirectRewards = task.rewards != null && !task.rewards.isEmpty();
                boolean hasPool = task.rewardPool != null && !task.rewardPool.isBlank();
                if (hasDirectRewards && hasPool) {
                    DailyBountyMod.LOGGER.warn(
                            "Task {} defines both rewards and rewardPool. Direct rewards take precedence.",
                            task.id);
                }
                if (hasDirectRewards) {
                    if (!validateRewardList(task.rewards, location + ".rewards")) {
                        throw new IllegalArgumentException("direct rewards are invalid");
                    }
                } else if (allowPools && hasPool) {
                    if (!hasRewardPool(task.rewardPool)) {
                        throw new IllegalArgumentException(
                                "rewardPool does not exist or is invalid: " + task.rewardPool);
                    }
                } else {
                    throw new IllegalArgumentException("task has no usable rewards or rewardPool");
                }
                ids.add(task.id);
                valid.add(task);
            } catch (RuntimeException exception) {
                DailyBountyMod.LOGGER.warn(
                        "Ignoring invalid task {}: {}", location, exception.getMessage());
            }
        }
        return valid;
    }

    private static void validateTaskCore(TaskDefinition task, String location) {
        if (task == null) {
            throw new IllegalArgumentException("task must be an object");
        }
        requireText(task.id, location + ".id");
        if (!task.id.matches("[a-z0-9_\\-.]+")) {
            throw new IllegalArgumentException("id contains unsupported characters");
        }
        requireText(task.title, location + ".title");
        requireText(task.description, location + ".description");
        if (task.type == null) {
            throw new IllegalArgumentException("type is missing or unsupported");
        }
        requireText(task.target, location + ".target");
        if (task.type == TaskType.HARVEST_CROP
                && !HarvestCropRules.isSupportedTarget(task.target)) {
            throw new IllegalArgumentException(
                    "harvest_crop target is not supported: " + task.target);
        }
        if (task.type == TaskType.SUBMIT_ITEM && task.target.startsWith("#")) {
            throw new IllegalArgumentException(
                    "submit_item does not support item tags: " + task.target);
        }
        if (task.type == TaskType.FISHING
                && !"#minecraft:fishes".equals(task.target)) {
            throw new IllegalArgumentException(
                    "fishing only supports target #minecraft:fishes");
        }
        if (task.type == TaskType.EXPLORE_BIOME && task.target.startsWith("#")) {
            throw new IllegalArgumentException(
                    "explore_biome does not support biome tags");
        }
        if (task.type == TaskType.VILLAGER_TRADE
                && !"any".equals(task.target)) {
            throw new IllegalArgumentException(
                    "villager_trade only supports target any");
        }
        String id = task.target.startsWith("#") ? task.target.substring(1) : task.target;
        if (task.type != TaskType.VILLAGER_TRADE
                && Identifier.tryParse(id) == null) {
            throw new IllegalArgumentException("target is not a valid identifier: " + task.target);
        }
        if (task.amount <= 0) {
            throw new IllegalArgumentException("amount must be greater than zero");
        }
    }

    private static boolean validateRewardList(List<RewardDefinition> rewards, String location) {
        for (int index = 0; index < rewards.size(); index++) {
            RewardDefinition reward = rewards.get(index);
            if (reward == null || reward.type == null) {
                DailyBountyMod.LOGGER.warn("{}.{} has no supported type", location, index);
                return false;
            }
            switch (reward.type) {
                case ITEM -> {
                    if (reward.item == null || Identifier.tryParse(reward.item) == null
                            || reward.count == null || reward.count <= 0) {
                        DailyBountyMod.LOGGER.warn("{}.{} has an invalid item reward", location, index);
                        return false;
                    }
                }
                case XP -> {
                    if (reward.amount == null || reward.amount <= 0) {
                        DailyBountyMod.LOGGER.warn("{}.{} has an invalid xp reward", location, index);
                        return false;
                    }
                }
            }
        }
        return true;
    }

    private boolean isTargetAvailable(TaskDefinition task) {
        if (task.type == TaskType.VILLAGER_TRADE) {
            return "any".equals(task.target);
        }
        String rawTarget = task.target;
        boolean tagTarget = rawTarget.startsWith("#");
        Identifier id = Identifier.tryParse(tagTarget ? rawTarget.substring(1) : rawTarget);
        if (id == null) {
            return false;
        }
        if (!tagTarget) {
            return switch (task.type) {
                case KILL_ENTITY -> BuiltInRegistries.ENTITY_TYPE.containsKey(id);
                case MINE_BLOCK, HARVEST_CROP -> BuiltInRegistries.BLOCK.containsKey(id);
                case FISHING -> false;
                case EXPLORE_BIOME ->
                        availableBiomeIds == null || availableBiomeIds.contains(id);
                case VILLAGER_TRADE -> false;
                case SUBMIT_ITEM, COLLECT_ITEM, CRAFT_ITEM ->
                        BuiltInRegistries.ITEM.containsKey(id);
            };
        }
        if (task.type == TaskType.KILL_ENTITY && id.toString().equals("minecraft:hostile")) {
            return true;
        }
        return switch (task.type) {
            case KILL_ENTITY -> {
                TagKey<EntityType<?>> tag = TagKey.create(Registries.ENTITY_TYPE, id);
                yield BuiltInRegistries.ENTITY_TYPE.getTagOrEmpty(tag)
                        .iterator().hasNext();
            }
            case MINE_BLOCK -> {
                TagKey<Block> tag = TagKey.create(Registries.BLOCK, id);
                yield BuiltInRegistries.BLOCK.getTagOrEmpty(tag)
                        .iterator().hasNext();
            }
            case HARVEST_CROP -> false;
            case SUBMIT_ITEM -> false;
            case EXPLORE_BIOME -> false;
            case VILLAGER_TRADE -> false;
            case FISHING, COLLECT_ITEM, CRAFT_ITEM -> {
                TagKey<Item> tag = TagKey.create(Registries.ITEM, id);
                yield BuiltInRegistries.ITEM.getTagOrEmpty(tag)
                        .iterator().hasNext();
            }
        };
    }

    private boolean hasRewardPool(String poolName) {
        if (categoryPoolMode) {
            RewardProfileDefinition profile = rewardProfiles.get(getRewardProfile());
            if (profile != null && profile.rewardPools != null
                    && profile.rewardPools.containsKey(poolName)) {
                return true;
            }
        }
        return rewardPools.containsKey(poolName);
    }

    private List<TaskDefinition> filterUnavailableBiomeTasks(
            List<TaskDefinition> tasks, String section) {
        if (tasks == null || availableBiomeIds == null || tasks.isEmpty()) {
            return tasks;
        }
        List<TaskDefinition> valid = new ArrayList<>(tasks.size());
        for (TaskDefinition task : tasks) {
            if (task.type != TaskType.EXPLORE_BIOME) {
                valid.add(task);
                continue;
            }
            Identifier id = Identifier.tryParse(task.target);
            if (id != null && availableBiomeIds.contains(id)) {
                valid.add(task);
            } else {
                DailyBountyMod.LOGGER.warn(
                        "Ignoring invalid task {}.{}: biome target {} does not exist",
                        section, task.id, task.target);
            }
        }
        return valid;
    }

    private static boolean areRewardsAvailable(List<RewardDefinition> rewards) {
        if (rewards.isEmpty()) {
            return false;
        }
        for (RewardDefinition reward : rewards) {
            if (reward.type == RewardDefinition.RewardType.ITEM) {
                Identifier id = Identifier.tryParse(reward.item);
                if (id == null || !BuiltInRegistries.ITEM.containsKey(id)) {
                    return false;
                }
            }
        }
        return true;
    }

    private static void requireText(String value, String location) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(location + " must not be blank");
        }
    }

    private static BountyConfig createDefault() {
        BountyConfig config = new BountyConfig();
        config.schemaVersion = CURRENT_SCHEMA_VERSION;
        config.mode = DEFAULT_MODE;
        config.rewardProfile = DEFAULT_REWARD_PROFILE;
        config.selection = new SelectionSettings();
        config.selection.dailyCount = 6;
        config.selection.weeklyCount = 3;
        config.selection.dailySlots = defaultDailySlots();
        config.selection.weeklySlots = defaultWeeklySlots();
        config.poolMode = true;
        config.categoryPoolMode = true;

        config.rewardPools.put("daily_combat_basic", pool(
                RewardDefinition.item("minecraft:arrow", 8),
                RewardDefinition.xp(25)));
        config.rewardPools.put("daily_combat_hard", pool(
                RewardDefinition.item("minecraft:iron_ingot", 2),
                RewardDefinition.xp(45)));
        config.rewardPools.put("daily_hunt_light", pool(
                RewardDefinition.item("minecraft:bread", 3),
                RewardDefinition.xp(18)));
        config.rewardPools.put("daily_mining_basic", pool(
                RewardDefinition.item("minecraft:torch", 16),
                RewardDefinition.xp(20)));
        config.rewardPools.put("daily_mining_ore", pool(
                RewardDefinition.item("minecraft:iron_ingot", 2),
                RewardDefinition.xp(35)));
        config.rewardPools.put("daily_farming_basic", pool(
                RewardDefinition.item("minecraft:bone_meal", 4),
                RewardDefinition.xp(20)));
        config.rewardPools.put("weekly_combat", pool(
                RewardDefinition.item("minecraft:iron_ingot", 6),
                RewardDefinition.item("minecraft:arrow", 24),
                RewardDefinition.xp(180)));
        config.rewardPools.put("weekly_combat_hard", pool(
                RewardDefinition.item("minecraft:diamond", 1),
                RewardDefinition.item("minecraft:emerald", 3),
                RewardDefinition.xp(280)));
        config.rewardPools.put("weekly_mining", pool(
                RewardDefinition.item("minecraft:iron_ingot", 4),
                RewardDefinition.item("minecraft:torch", 32),
                RewardDefinition.xp(160)));
        config.rewardPools.put("weekly_mining_ore", pool(
                RewardDefinition.item("minecraft:gold_ingot", 4),
                RewardDefinition.item("minecraft:lapis_lazuli", 12),
                RewardDefinition.xp(220)));
        config.rewardPools.put("weekly_mining_hard", pool(
                RewardDefinition.item("minecraft:emerald", 4),
                RewardDefinition.item("minecraft:redstone", 16),
                RewardDefinition.xp(260)));
        config.rewardPools.put("weekly_farming", pool(
                RewardDefinition.item("minecraft:golden_carrot", 8),
                RewardDefinition.item("minecraft:emerald", 3),
                RewardDefinition.xp(180)));
        config.rewardPools.put("weekly_trade", pool(
                RewardDefinition.item("minecraft:emerald", 5),
                RewardDefinition.xp(180)));
        config.rewardPools.put("weekly_challenge", pool(
                RewardDefinition.item("minecraft:diamond", 1),
                RewardDefinition.item("minecraft:gold_ingot", 4),
                RewardDefinition.xp(350)));

        config.rewardProfiles.put(
                "vanilla_balanced",
                new RewardProfileDefinition(copyPools(config.rewardPools)));
        config.rewardProfiles.put(
                "vanilla_plus",
                new RewardProfileDefinition(createVanillaPlusPools()));
        config.rewardProfiles.put(
                "modpack_support",
                new RewardProfileDefinition(createModpackSupportPools()));

        // Daily combat and light hunting.
        config.dailyPool.add(task("daily_kill_8_zombies", "清理僵尸", "击杀 8 只僵尸",
                TaskType.KILL_ENTITY, "minecraft:zombie", 8, "daily_combat_basic"));
        config.dailyPool.add(task("daily_kill_6_skeletons", "白骨巡逻", "击杀 6 只骷髅",
                TaskType.KILL_ENTITY, "minecraft:skeleton", 6, "daily_combat_basic"));
        config.dailyPool.add(task("daily_kill_6_spiders", "清除蛛患", "击杀 6 只蜘蛛",
                TaskType.KILL_ENTITY, "minecraft:spider", 6, "daily_combat_basic"));
        config.dailyPool.add(task("daily_kill_4_creepers", "防爆演练", "击杀 4 只苦力怕",
                TaskType.KILL_ENTITY, "minecraft:creeper", 4, "daily_combat_hard"));
        config.dailyPool.add(task("daily_kill_4_drowned", "水岸清理", "击杀 4 只溺尸",
                TaskType.KILL_ENTITY, "minecraft:drowned", 4, "daily_combat_hard"));
        config.dailyPool.add(task("daily_kill_2_endermen", "末影追踪", "击杀 2 只末影人",
                TaskType.KILL_ENTITY, "minecraft:enderman", 2, "daily_combat_hard"));
        config.dailyPool.add(task("daily_kill_12_hostiles", "怪物清剿", "击杀 12 只敌对生物",
                TaskType.KILL_ENTITY, "#minecraft:hostile", 12, "daily_combat_basic"));
        config.dailyPool.add(task("daily_hunt_4_cows", "牧场补给", "击杀 4 头牛",
                TaskType.KILL_ENTITY, TaskCategory.FLEX,
                "minecraft:cow", 4, "daily_hunt_light"));
        config.dailyPool.add(task("daily_hunt_5_pigs", "野外狩猎", "击杀 5 头猪",
                TaskType.KILL_ENTITY, TaskCategory.FLEX,
                "minecraft:pig", 5, "daily_hunt_light"));
        config.dailyPool.add(task("daily_hunt_5_sheep", "羊群管理", "击杀 5 只羊",
                TaskType.KILL_ENTITY, TaskCategory.FLEX,
                "minecraft:sheep", 5, "daily_hunt_light"));
        config.dailyPool.add(task("daily_hunt_6_chickens", "禽类补给", "击杀 6 只鸡",
                TaskType.KILL_ENTITY, TaskCategory.FLEX,
                "minecraft:chicken", 6, "daily_hunt_light"));

        // Daily farming. Growth-stage crops count only when mature.
        config.dailyPool.add(task("daily_harvest_16_wheat", "麦浪丰收", "收获 16 个成熟小麦",
                TaskType.HARVEST_CROP, "minecraft:wheat", 16, "daily_farming_basic"));
        config.dailyPool.add(task("daily_harvest_12_carrots", "胡萝卜采收", "收获 12 个成熟胡萝卜",
                TaskType.HARVEST_CROP, "minecraft:carrots", 12, "daily_farming_basic"));
        config.dailyPool.add(task("daily_harvest_12_potatoes", "土豆入仓", "收获 12 个成熟土豆",
                TaskType.HARVEST_CROP, "minecraft:potatoes", 12, "daily_farming_basic"));
        config.dailyPool.add(task("daily_harvest_8_beetroots", "甜菜小收成", "收获 8 个成熟甜菜根",
                TaskType.HARVEST_CROP, "minecraft:beetroots", 8, "daily_farming_basic"));
        config.dailyPool.add(task("daily_harvest_6_sugar_cane", "甘蔗收割", "收获 6 段非根部甘蔗",
                TaskType.HARVEST_CROP, "minecraft:sugar_cane", 6, "daily_farming_basic"));
        config.dailyPool.add(task("daily_harvest_6_bamboo", "竹材修剪", "收获 6 段非根部竹子",
                TaskType.HARVEST_CROP, "minecraft:bamboo", 6, "daily_farming_basic"));
        config.dailyPool.add(task("daily_harvest_4_pumpkins", "南瓜采收", "收获 4 个南瓜果实",
                TaskType.HARVEST_CROP, "minecraft:pumpkin", 4, "daily_farming_basic"));
        config.dailyPool.add(task("daily_harvest_4_melons", "西瓜采收", "收获 4 个西瓜果实",
                TaskType.HARVEST_CROP, "minecraft:melon", 4, "daily_farming_basic"));

        // Daily item submissions. These progress only through /bounty submit.
        config.dailyPool.add(task("daily_submit_32_rotten_flesh", "腐肉回收", "上交 32 个腐肉",
                TaskType.SUBMIT_ITEM, "minecraft:rotten_flesh", 32, "daily_combat_basic"));
        config.dailyPool.add(task("daily_submit_16_bones", "白骨回收", "上交 16 个骨头",
                TaskType.SUBMIT_ITEM, "minecraft:bone", 16, "daily_combat_basic"));
        config.dailyPool.add(task("daily_submit_16_wheat", "粮食征收", "上交 16 个小麦",
                TaskType.SUBMIT_ITEM, "minecraft:wheat", 16, "daily_farming_basic"));
        config.dailyPool.add(task("daily_submit_12_carrots", "胡萝卜征收", "上交 12 个胡萝卜",
                TaskType.SUBMIT_ITEM, "minecraft:carrot", 12, "daily_farming_basic"));
        config.dailyPool.add(task("daily_submit_12_potatoes", "土豆征收", "上交 12 个土豆",
                TaskType.SUBMIT_ITEM, "minecraft:potato", 12, "daily_farming_basic"));
        config.dailyPool.add(task("daily_submit_4_iron_ingots", "铁锭征集", "上交 4 个铁锭",
                TaskType.SUBMIT_ITEM, "minecraft:iron_ingot", 4, "daily_mining_basic"));

        // Daily fishing. Vanilla FISH_CAUGHT advances only for fishing loot in #minecraft:fishes.
        config.dailyPool.add(task("daily_fishing_3", "悠闲垂钓", "通过钓鱼竿成功钓到鱼 3 次",
                TaskType.FISHING, "#minecraft:fishes", 3, "daily_hunt_light"));
        config.dailyPool.add(task("daily_fishing_5", "水岸收获", "通过钓鱼竿成功钓到鱼 5 次",
                TaskType.FISHING, "#minecraft:fishes", 5, "daily_mining_basic"));
        config.dailyPool.add(task("daily_fishing_6", "今日渔获", "通过钓鱼竿成功钓到鱼 6 次",
                TaskType.FISHING, "#minecraft:fishes", 6, "daily_mining_ore"));

        // Daily exploration uses common Overworld biomes and remains a flex category.
        config.dailyPool.add(task("daily_explore_desert", "探索沙漠", "前往指定群系：沙漠",
                TaskType.EXPLORE_BIOME, "minecraft:desert", 1, "daily_mining_basic"));
        config.dailyPool.add(task("daily_explore_swamp", "探索沼泽", "前往指定群系：沼泽",
                TaskType.EXPLORE_BIOME, "minecraft:swamp", 1, "daily_hunt_light"));
        config.dailyPool.add(task("daily_explore_taiga", "探索针叶林", "前往指定群系：针叶林",
                TaskType.EXPLORE_BIOME, "minecraft:taiga", 1, "daily_hunt_light"));
        config.dailyPool.add(task("daily_explore_forest", "探索森林",
                "前往指定群系：森林", TaskType.EXPLORE_BIOME,
                "minecraft:forest", 1, "daily_farming_basic"));

        // Daily mining. Vanilla ore/log tags include their common variants.
        config.dailyPool.add(task("daily_mine_48_stone", "采石日常", "挖掘 48 个石头",
                TaskType.MINE_BLOCK, "minecraft:stone", 48, "daily_mining_basic"));
        config.dailyPool.add(task("daily_mine_12_coal_ores", "煤炭补给", "挖掘 12 个煤矿石",
                TaskType.MINE_BLOCK, "#minecraft:coal_ores", 12, "daily_mining_ore"));
        config.dailyPool.add(task("daily_mine_10_iron_ores", "铁矿勘探", "挖掘 10 个铁矿石",
                TaskType.MINE_BLOCK, "#minecraft:iron_ores", 10, "daily_mining_ore"));
        config.dailyPool.add(task("daily_mine_16_copper_ores", "铜矿开采", "挖掘 16 个铜矿石",
                TaskType.MINE_BLOCK, "#minecraft:copper_ores", 16, "daily_mining_ore"));
        config.dailyPool.add(task("daily_mine_48_deepslate", "深层作业", "挖掘 48 个深板岩",
                TaskType.MINE_BLOCK, "minecraft:deepslate", 48, "daily_mining_basic"));
        config.dailyPool.add(task("daily_mine_64_dirt", "整理地形", "挖掘 64 个泥土",
                TaskType.MINE_BLOCK, "minecraft:dirt", 64, "daily_mining_basic"));
        config.dailyPool.add(task("daily_mine_32_sand", "沙地取材", "挖掘 32 个沙子",
                TaskType.MINE_BLOCK, "minecraft:sand", 32, "daily_mining_basic"));
        config.dailyPool.add(task("daily_mine_32_gravel", "筛选砂砾", "挖掘 32 个沙砾",
                TaskType.MINE_BLOCK, "minecraft:gravel", 32, "daily_mining_basic"));
        config.dailyPool.add(task("daily_mine_16_clay", "河岸黏土", "挖掘 16 个黏土块",
                TaskType.MINE_BLOCK, "minecraft:clay", 16, "daily_mining_ore"));
        config.dailyPool.add(task("daily_chop_24_logs", "木材储备", "采集 24 个原木",
                TaskType.MINE_BLOCK, "#minecraft:logs", 24, "daily_mining_basic"));
        config.dailyPool.add(task("daily_mine_32_granite", "花岗岩采样", "挖掘 32 个花岗岩",
                TaskType.MINE_BLOCK, "minecraft:granite", 32, "daily_mining_basic"));
        config.dailyPool.add(task("daily_mine_32_andesite", "安山岩采样", "挖掘 32 个安山岩",
                TaskType.MINE_BLOCK, "minecraft:andesite", 32, "daily_mining_basic"));
        config.dailyPool.add(task("daily_mine_32_diorite", "闪长岩采样", "挖掘 32 个闪长岩",
                TaskType.MINE_BLOCK, "minecraft:diorite", 32, "daily_mining_basic"));

        // Weekly combat.
        config.weeklyPool.add(task("weekly_kill_40_zombies", "僵尸清剿周", "击杀 40 只僵尸",
                TaskType.KILL_ENTITY, TaskCategory.LONG_TERM,
                "minecraft:zombie", 40, "weekly_combat"));
        config.weeklyPool.add(task("weekly_kill_32_skeletons", "白骨猎人", "击杀 32 只骷髅",
                TaskType.KILL_ENTITY, TaskCategory.LONG_TERM,
                "minecraft:skeleton", 32, "weekly_combat"));
        config.weeklyPool.add(task("weekly_kill_24_spiders", "蛛网终结者", "击杀 24 只蜘蛛",
                TaskType.KILL_ENTITY, "minecraft:spider", 24, "weekly_combat"));
        config.weeklyPool.add(task("weekly_kill_18_creepers", "爆炸物处理", "击杀 18 只苦力怕",
                TaskType.KILL_ENTITY, "minecraft:creeper", 18, "weekly_combat_hard"));
        config.weeklyPool.add(task("weekly_kill_8_endermen", "末影猎手", "击杀 8 只末影人",
                TaskType.KILL_ENTITY, "minecraft:enderman", 8, "weekly_combat_hard"));
        config.weeklyPool.add(task("weekly_kill_70_hostiles", "怪物猎人", "击杀 70 只敌对生物",
                TaskType.KILL_ENTITY, TaskCategory.LONG_TERM,
                "#minecraft:hostile", 70, "weekly_combat"));

        // Weekly fishing remains a flex candidate under the existing selector.
        config.weeklyPool.add(task("weekly_fishing_20", "本周渔获", "通过钓鱼竿成功钓到鱼 20 次",
                TaskType.FISHING, "#minecraft:fishes", 20, "weekly_mining"));

        // Weekly exploration remains optional flex content under the existing selector.
        config.weeklyPool.add(task("weekly_explore_cherry_grove", "探访樱花树林",
                "前往指定群系：樱花树林", TaskType.EXPLORE_BIOME,
                "minecraft:cherry_grove", 1, "weekly_mining"));
        config.weeklyPool.add(task("weekly_explore_jungle", "探访丛林",
                "前往指定群系：丛林", TaskType.EXPLORE_BIOME,
                "minecraft:jungle", 1, "weekly_mining"));

        // Weekly long-term and specialist tasks.
        config.weeklyPool.add(task("weekly_mine_320_stone", "大型采石工程", "挖掘 320 个石头",
                TaskType.MINE_BLOCK, TaskCategory.LONG_TERM,
                "minecraft:stone", 320, "weekly_mining"));
        config.weeklyPool.add(task("weekly_mine_256_deepslate", "深层矿工", "挖掘 256 个深板岩",
                TaskType.MINE_BLOCK, TaskCategory.LONG_TERM,
                "minecraft:deepslate", 256, "weekly_mining"));
        config.weeklyPool.add(task("weekly_mine_48_coal_ores", "煤矿储备", "挖掘 48 个煤矿石",
                TaskType.MINE_BLOCK, "#minecraft:coal_ores", 48, "weekly_mining_ore"));
        config.weeklyPool.add(task("weekly_mine_40_iron_ores", "铁矿工程", "挖掘 40 个铁矿石",
                TaskType.MINE_BLOCK, "#minecraft:iron_ores", 40, "weekly_mining_ore"));
        config.weeklyPool.add(task("weekly_mine_72_copper_ores", "铜矿工程", "挖掘 72 个铜矿石",
                TaskType.MINE_BLOCK, TaskCategory.LONG_TERM,
                "#minecraft:copper_ores", 72, "weekly_mining_ore"));
        config.weeklyPool.add(task("weekly_mine_24_redstone_ores", "红石勘探", "挖掘 24 个红石矿石",
                TaskType.MINE_BLOCK, "#minecraft:redstone_ores", 24, "weekly_mining_hard"));

        // Weekly farming and trade remain available for custom slot layouts and flex.
        config.weeklyPool.add(task("weekly_harvest_64_wheat", "麦田储备", "收获 64 个成熟小麦",
                TaskType.HARVEST_CROP, "minecraft:wheat", 64, "weekly_farming"));
        config.weeklyPool.add(task("weekly_harvest_32_sugar_cane", "甘蔗储备",
                "收获 32 段非根部甘蔗", TaskType.HARVEST_CROP,
                "minecraft:sugar_cane", 32, "weekly_farming"));
        config.weeklyPool.add(task("weekly_trade_8", "村镇往来",
                "与村民或商人完成 8 次交易", TaskType.VILLAGER_TRADE,
                "any", 8, "weekly_trade"));
        config.weeklyPool.add(task("weekly_trade_16", "商路繁荣",
                "与村民或商人完成 16 次交易", TaskType.VILLAGER_TRADE,
                "any", 16, "weekly_trade"));

        // Challenge uses existing kill_entity progress; no separate boss type.
        config.weeklyPool.add(task("weekly_challenge_ravager", "击败劫掠兽",
                "击败 1 只劫掠兽", TaskType.KILL_ENTITY, TaskCategory.CHALLENGE,
                "minecraft:ravager", 1, "weekly_challenge"));
        config.weeklyPool.add(task("weekly_challenge_elder_guardian", "深海挑战",
                "击败 1 只远古守卫者", TaskType.KILL_ENTITY, TaskCategory.CHALLENGE,
                "minecraft:elder_guardian", 1, "weekly_challenge"));
        // Keep legacy arrays out of newly generated schema v3 JSON.
        config.daily = null;
        config.weekly = null;
        return config;
    }

    private static List<CategorySlot> defaultDailySlots() {
        return new ArrayList<>(List.of(
                new CategorySlot(TaskCategory.COMBAT, 1),
                new CategorySlot(TaskCategory.MINING, 1),
                new CategorySlot(TaskCategory.FARMING, 1),
                new CategorySlot(TaskCategory.FISHING, 1),
                new CategorySlot(TaskCategory.EXPLORATION, 1),
                new CategorySlot(TaskCategory.FLEX, 1)));
    }

    private static List<CategorySlot> defaultWeeklySlots() {
        return new ArrayList<>(List.of(
                new CategorySlot(TaskCategory.LONG_TERM, 1),
                new CategorySlot(TaskCategory.FLEX, 2)));
    }

    private static Map<String, RewardPoolDefinition> copyPools(
            Map<String, RewardPoolDefinition> source) {
        Map<String, RewardPoolDefinition> copy = new LinkedHashMap<>();
        source.forEach((name, definition) ->
                copy.put(name, new RewardPoolDefinition(definition.rewards)));
        return copy;
    }

    private static Map<String, RewardPoolDefinition> createVanillaPlusPools() {
        Map<String, RewardPoolDefinition> pools = new LinkedHashMap<>();
        pools.put("daily_combat_basic", pool(
                RewardDefinition.item("minecraft:arrow", 16),
                RewardDefinition.item("minecraft:emerald", 1),
                RewardDefinition.xp(45)));
        pools.put("daily_combat_hard", pool(
                RewardDefinition.item("minecraft:iron_ingot", 3),
                RewardDefinition.item("minecraft:emerald", 1),
                RewardDefinition.xp(75)));
        pools.put("daily_hunt_light", pool(
                RewardDefinition.item("minecraft:cooked_beef", 4),
                RewardDefinition.xp(35)));
        pools.put("daily_mining_basic", pool(
                RewardDefinition.item("minecraft:torch", 24),
                RewardDefinition.item("minecraft:redstone", 8),
                RewardDefinition.xp(40)));
        pools.put("daily_mining_ore", pool(
                RewardDefinition.item("minecraft:iron_ingot", 3),
                RewardDefinition.item("minecraft:lapis_lazuli", 6),
                RewardDefinition.xp(60)));
        pools.put("daily_farming_basic", pool(
                RewardDefinition.item("minecraft:bone_meal", 8),
                RewardDefinition.item("minecraft:golden_carrot", 2),
                RewardDefinition.xp(40)));
        pools.put("weekly_combat", pool(
                RewardDefinition.item("minecraft:iron_ingot", 8),
                RewardDefinition.item("minecraft:arrow", 32),
                RewardDefinition.item("minecraft:emerald", 4),
                RewardDefinition.xp(300)));
        pools.put("weekly_combat_hard", pool(
                RewardDefinition.item("minecraft:diamond", 1),
                RewardDefinition.item("minecraft:emerald", 6),
                RewardDefinition.item("minecraft:gold_ingot", 4),
                RewardDefinition.xp(450)));
        pools.put("weekly_mining", pool(
                RewardDefinition.item("minecraft:iron_ingot", 8),
                RewardDefinition.item("minecraft:torch", 48),
                RewardDefinition.item("minecraft:redstone", 16),
                RewardDefinition.xp(280)));
        pools.put("weekly_mining_ore", pool(
                RewardDefinition.item("minecraft:gold_ingot", 6),
                RewardDefinition.item("minecraft:lapis_lazuli", 24),
                RewardDefinition.xp(360)));
        pools.put("weekly_mining_hard", pool(
                RewardDefinition.item("minecraft:diamond", 1),
                RewardDefinition.item("minecraft:emerald", 6),
                RewardDefinition.item("minecraft:redstone", 32),
                RewardDefinition.xp(440)));
        pools.put("weekly_farming", pool(
                RewardDefinition.item("minecraft:golden_carrot", 16),
                RewardDefinition.item("minecraft:emerald", 6),
                RewardDefinition.xp(300)));
        pools.put("weekly_trade", pool(
                RewardDefinition.item("minecraft:emerald", 10),
                RewardDefinition.item("minecraft:gold_ingot", 2),
                RewardDefinition.xp(320)));
        pools.put("weekly_challenge", pool(
                RewardDefinition.item("minecraft:diamond", 1),
                RewardDefinition.item("minecraft:gold_ingot", 8),
                RewardDefinition.item("minecraft:emerald", 8),
                RewardDefinition.xp(550)));
        return pools;
    }

    private static Map<String, RewardPoolDefinition> createModpackSupportPools() {
        Map<String, RewardPoolDefinition> pools = new LinkedHashMap<>();
        pools.put("daily_combat_basic", pool(
                RewardDefinition.item("minecraft:arrow", 24),
                RewardDefinition.item("minecraft:cooked_beef", 4),
                RewardDefinition.xp(60)));
        pools.put("daily_combat_hard", pool(
                RewardDefinition.item("minecraft:iron_ingot", 4),
                RewardDefinition.item("minecraft:arrow", 24),
                RewardDefinition.xp(90)));
        pools.put("daily_hunt_light", pool(
                RewardDefinition.item("minecraft:cooked_beef", 8),
                RewardDefinition.item("minecraft:torch", 16),
                RewardDefinition.xp(50)));
        pools.put("daily_mining_basic", pool(
                RewardDefinition.item("minecraft:torch", 32),
                RewardDefinition.item("minecraft:redstone", 12),
                RewardDefinition.xp(60)));
        pools.put("daily_mining_ore", pool(
                RewardDefinition.item("minecraft:iron_ingot", 4),
                RewardDefinition.item("minecraft:lapis_lazuli", 12),
                RewardDefinition.xp(90)));
        pools.put("daily_farming_basic", pool(
                RewardDefinition.item("minecraft:bread", 8),
                RewardDefinition.item("minecraft:bone_meal", 12),
                RewardDefinition.xp(60)));
        pools.put("weekly_combat", pool(
                RewardDefinition.item("minecraft:iron_ingot", 12),
                RewardDefinition.item("minecraft:arrow", 64),
                RewardDefinition.item("minecraft:cooked_beef", 16),
                RewardDefinition.xp(400)));
        pools.put("weekly_combat_hard", pool(
                RewardDefinition.item("minecraft:iron_ingot", 12),
                RewardDefinition.item("minecraft:emerald", 8),
                RewardDefinition.item("minecraft:gold_ingot", 6),
                RewardDefinition.xp(650)));
        pools.put("weekly_mining", pool(
                RewardDefinition.item("minecraft:iron_ingot", 12),
                RewardDefinition.item("minecraft:torch", 64),
                RewardDefinition.item("minecraft:redstone", 32),
                RewardDefinition.xp(420)));
        pools.put("weekly_mining_ore", pool(
                RewardDefinition.item("minecraft:gold_ingot", 8),
                RewardDefinition.item("minecraft:lapis_lazuli", 32),
                RewardDefinition.item("minecraft:redstone", 32),
                RewardDefinition.xp(520)));
        pools.put("weekly_mining_hard", pool(
                RewardDefinition.item("minecraft:iron_ingot", 12),
                RewardDefinition.item("minecraft:emerald", 8),
                RewardDefinition.item("minecraft:redstone", 32),
                RewardDefinition.xp(700)));
        pools.put("weekly_farming", pool(
                RewardDefinition.item("minecraft:golden_carrot", 24),
                RewardDefinition.item("minecraft:emerald", 8),
                RewardDefinition.xp(400)));
        pools.put("weekly_trade", pool(
                RewardDefinition.item("minecraft:emerald", 16),
                RewardDefinition.item("minecraft:lapis_lazuli", 16),
                RewardDefinition.xp(450)));
        pools.put("weekly_challenge", pool(
                RewardDefinition.item("minecraft:diamond", 1),
                RewardDefinition.item("minecraft:gold_ingot", 12),
                RewardDefinition.item("minecraft:emerald", 12),
                RewardDefinition.xp(750)));
        return pools;
    }

    private static RewardPoolDefinition pool(RewardDefinition... rewards) {
        return new RewardPoolDefinition(List.of(rewards));
    }

    private static TaskDefinition task(
            String id, String title, String description, TaskType type,
            String target, int amount, String rewardPool) {
        return task(id, title, description, type, TaskCategory.infer(type),
                target, amount, rewardPool);
    }

    private static TaskDefinition task(
            String id, String title, String description, TaskType type,
            TaskCategory category, String target, int amount, String rewardPool) {
        TaskDefinition task = new TaskDefinition(
                id, title, description, type, target, amount, rewardPool);
        task.category = category;
        return task;
    }

    /** Refresh offsets are evaluated against the overworld day cycle. */
    public static final class RefreshSettings {
        public int dailyRefreshHour = 0;
        public String weeklyRefreshDay = "MONDAY";
        public int weeklyRefreshHour = 0;

        public DayOfWeek weeklyDay() {
            return DayOfWeek.valueOf(weeklyRefreshDay.toUpperCase(Locale.ROOT));
        }

        private void validate() {
            if (dailyRefreshHour < 0 || dailyRefreshHour > 23) {
                throw new IllegalArgumentException(
                        "settings.dailyRefreshHour must be between 0 and 23");
            }
            if (weeklyRefreshHour < 0 || weeklyRefreshHour > 23) {
                throw new IllegalArgumentException(
                        "settings.weeklyRefreshHour must be between 0 and 23");
            }
            try {
                weeklyDay();
            } catch (RuntimeException exception) {
                throw new IllegalArgumentException(
                        "settings.weeklyRefreshDay must be a weekday name such as MONDAY",
                        exception);
            }
        }
    }
}
