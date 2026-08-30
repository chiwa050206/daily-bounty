package com.example.dailybounty.network;

import com.example.dailybounty.DailyBountyMod;
import com.example.dailybounty.config.BountyConfig;
import com.example.dailybounty.config.RecoverableConfigFile;
import com.example.dailybounty.config.RewardDefinition;
import com.example.dailybounty.config.RewardProfileDefinition;
import com.example.dailybounty.config.RewardPoolDefinition;
import com.example.dailybounty.config.TaskDefinition;
import com.example.dailybounty.data.BountyStateManager;
import com.example.dailybounty.editor.BountyEditorSnapshot;
import com.example.dailybounty.editor.BountyEditorSnapshotBuilder;
import com.example.dailybounty.event.BountyNotificationTracker;
import com.example.dailybounty.event.FishingProgressTracker;
import com.example.dailybounty.event.TradeProgressTracker;
import com.example.dailybounty.task.HarvestCropRules;
import com.example.dailybounty.task.TaskCategory;
import com.example.dailybounty.task.TaskType;
import com.example.dailybounty.util.TextUtil;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.command.DefaultPermissions;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.registry.DynamicRegistryManager;
import net.minecraft.registry.Registries;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;

import java.io.IOException;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Server-authoritative networking and persistence for the admin-only editor.
 */
public final class BountyEditorNetworking {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private BountyEditorNetworking() {
    }

    public static void registerCommon() {
        PayloadTypeRegistry.playS2C().register(
                EditorDataPayload.ID, EditorDataPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(
                RefreshPayload.ID, RefreshPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(
                SavePayload.ID, SavePayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(
                RefreshPayload.ID,
                (payload, context) -> open(context.player()));
        ServerPlayNetworking.registerGlobalReceiver(
                SavePayload.ID,
                (payload, context) -> save(context.player(), payload));
    }

    public static void open(ServerPlayerEntity player) {
        if (!canUseEditor(player, true)) {
            return;
        }
        send(player, buildSnapshot(player), "");
    }

    public static boolean canUseEditor(ServerPlayerEntity player, boolean notify) {
        boolean allowed = player != null && player.isCreative()
                && player.getPermissions().hasPermission(DefaultPermissions.GAMEMASTERS);
        if (!allowed && notify && player != null) {
            player.sendMessage(TextUtil.error(
                    "悬赏编辑器只能由创造模式管理员使用。"), false);
        }
        return allowed;
    }

    private static void save(ServerPlayerEntity player, SavePayload payload) {
        if (!canUseEditor(player, true)) {
            return;
        }
        BountyConfig current = DailyBountyMod.getConfig();
        if (current.getSchemaVersion() == null
                || current.getSchemaVersion() < BountyConfig.CURRENT_SCHEMA_VERSION
                || !current.isCategoryPoolMode()) {
            send(player, buildSnapshot(player),
                    "当前配置不是 schema v3，编辑器只读。");
            return;
        }

        List<String> warnings = new ArrayList<>();
        List<String> errors = new ArrayList<>();
        Map<String, RewardPoolDefinition> rootRewardPools =
                toRewardPools(payload.rootRewardPools(), "rewardPools", errors);
        String activeRewardProfileId = clean(payload.activeRewardProfileId());
        if (!activeRewardProfileId.equals(current.getRewardProfile())) {
            errors.add("active rewardProfile 不匹配：" + activeRewardProfileId);
        }
        Map<String, RewardPoolDefinition> activeProfileRewardPools =
                toRewardPools(payload.activeProfileRewardPools(),
                        "rewardProfiles." + current.getRewardProfile() + ".rewardPools",
                        errors);
        BountyConfig candidate = copyEditableConfig(current);
        candidate.rewardPools = rootRewardPools;
        candidate.rewardProfiles = copyRewardProfilesWithActive(
                current, current.getRewardProfile(), activeProfileRewardPools);
        Set<String> ids = new HashSet<>();
        List<TaskDefinition> daily = toTasks(
                candidate, payload.dailyTasks(), "dailyPool", ids, errors, warnings,
                player.getEntityWorld().getServer().getRegistryManager());
        List<TaskDefinition> weekly = toTasks(
                candidate, payload.weeklyTasks(), "weeklyPool", ids, errors, warnings,
                player.getEntityWorld().getServer().getRegistryManager());
        if (!errors.isEmpty()) {
            send(player, buildSnapshot(player),
                    "保存失败：" + String.join("；", errors));
            return;
        }

        candidate.dailyPool = daily;
        candidate.weeklyPool = weekly;
        Path configPath = BountyConfig.getPath();
        Path temporaryPath = null;
        Path backupPath = null;
        try {
            String serialized = GSON.toJson(candidate);
            Files.createDirectories(configPath.getParent());
            temporaryPath = Files.createTempFile(
                    configPath.getParent(), configPath.getFileName() + ".tmp-", ".json");
            writeCandidate(temporaryPath, serialized);
            validateCandidate(
                    temporaryPath, candidate,
                    player.getEntityWorld().getServer().getRegistryManager());
            BountyConfig.readValidated(configPath);
        } catch (Exception exception) {
            deleteTemporary(temporaryPath);
            DailyBountyMod.LOGGER.error(
                    "Could not prepare bounty editor config; live config was not replaced",
                    exception);
            send(player, buildSnapshot(player),
                    "保存失败：" + exception.getMessage());
            return;
        }

        try {
            RecoverableConfigFile.Result result = RecoverableConfigFile.install(
                    temporaryPath,
                    configPath,
                    () -> reloadAfterSave(player.getEntityWorld().getServer()),
                    path -> DailyBountyMod.LOGGER.warn(
                            "Atomic config replacement is unavailable for {}; using "
                                    + "recoverable non-atomic replacement",
                            path));
            temporaryPath = null;
            backupPath = result.backupPath();
        } catch (RecoverableConfigFile.InstallException exception) {
            backupPath = exception.getBackupPath();
            if (exception.isRollbackFailed()) {
                DailyBountyMod.LOGGER.error(
                        "CRITICAL: Could not restore bounty config from {}. "
                                + "Manual recovery is required.",
                        backupPath, exception);
                send(player, buildSnapshot(player),
                        "保存失败且自动恢复失败，需要人工从备份恢复："
                                + backupPath.toAbsolutePath());
            } else {
                DailyBountyMod.LOGGER.error(
                        "Could not install bounty editor config; restored {}",
                        backupPath, exception);
                send(player, buildSnapshot(player),
                        "保存失败，已恢复保存前配置："
                                + exception.getCause().getMessage());
            }
            deleteTemporary(temporaryPath);
            return;
        } catch (IOException exception) {
            DailyBountyMod.LOGGER.error(
                    "Could not back up bounty editor config; live config was not replaced",
                    exception);
            send(player, buildSnapshot(player),
                    "保存失败：无法创建保存前备份：" + exception.getMessage());
            deleteTemporary(temporaryPath);
            return;
        }

        BountyEditorSnapshot snapshot = buildSnapshot(player);
        String warningText = warnings.isEmpty()
                ? ""
                : " warning：" + String.join("；", warnings);
        player.sendMessage(TextUtil.success("配置已保存并重新加载。备份："
                + backupPath.getFileName()), false);
        send(player, snapshot, "配置已保存并重新加载。" + warningText);
    }

    private static List<TaskDefinition> toTasks(
            BountyConfig config,
            List<BountyEditorSnapshot.TaskEntry> entries,
            String section,
            Set<String> ids,
            List<String> errors,
            List<String> warnings,
            DynamicRegistryManager registryManager) {
        List<TaskDefinition> tasks = new ArrayList<>();
        for (int index = 0; index < entries.size(); index++) {
            BountyEditorSnapshot.TaskEntry entry = entries.get(index);
            String location = section + "[" + index + "]";
            TaskDefinition task = toTask(
                    config, entry, location, errors, warnings, registryManager);
            if (task == null) {
                continue;
            }
            if (!ids.add(task.id)) {
                errors.add(location + " id 重复：" + task.id);
                continue;
            }
            tasks.add(task);
        }
        return tasks;
    }

    private static Map<String, RewardPoolDefinition> toRewardPools(
            List<BountyEditorSnapshot.RewardPoolEntry> entries,
            String section,
            List<String> errors) {
        Map<String, RewardPoolDefinition> pools = new LinkedHashMap<>();
        List<BountyEditorSnapshot.RewardPoolEntry> safeEntries =
                entries == null ? List.of() : entries;
        for (int index = 0; index < safeEntries.size(); index++) {
            BountyEditorSnapshot.RewardPoolEntry entry = safeEntries.get(index);
            String location = section + "[" + index + "]";
            String name = clean(entry.name());
            if (name.isBlank() || !name.matches("[a-z0-9_\\-.]+")) {
                errors.add(location + " id 只能包含小写字母、数字、_、-、.");
                continue;
            }
            if (pools.containsKey(name)) {
                errors.add(location + " id 重复：" + name);
                continue;
            }
            List<RewardDefinition> rewards =
                    toRewards(entry.rewards(), location + ".rewards", errors);
            if (rewards.isEmpty()) {
                errors.add(location + " 至少需要一个奖励：" + name);
                continue;
            }
            pools.put(name, new RewardPoolDefinition(rewards));
        }
        return pools;
    }

    private static List<RewardDefinition> toRewards(
            List<BountyEditorSnapshot.RewardEntry> entries,
            String location,
            List<String> errors) {
        List<RewardDefinition> rewards = new ArrayList<>();
        List<BountyEditorSnapshot.RewardEntry> safeEntries =
                entries == null ? List.of() : entries;
        for (int index = 0; index < safeEntries.size(); index++) {
            BountyEditorSnapshot.RewardEntry entry = safeEntries.get(index);
            String entryLocation = location + "[" + index + "]";
            String type = clean(entry.type());
            if ("xp".equals(type)) {
                if (entry.amount() <= 0) {
                    errors.add(entryLocation + " xp 数量必须大于 0");
                    continue;
                }
                rewards.add(RewardDefinition.xp(entry.amount()));
                continue;
            }
            if (!"item".equals(type)) {
                errors.add(entryLocation + " reward type 不受支持：" + entry.type());
                continue;
            }
            String item = clean(entry.item());
            Identifier itemId = Identifier.tryParse(item);
            if (itemId == null || !Registries.ITEM.containsId(itemId)) {
                errors.add(entryLocation + " 物品不存在：" + item);
                continue;
            }
            if (entry.count() <= 0) {
                errors.add(entryLocation + " 物品数量必须大于 0");
                continue;
            }
            rewards.add(RewardDefinition.item(itemId.toString(), entry.count()));
        }
        return rewards;
    }

    private static TaskDefinition toTask(
            BountyConfig config,
            BountyEditorSnapshot.TaskEntry entry,
            String location,
            List<String> errors,
            List<String> warnings,
            DynamicRegistryManager registryManager) {
        String id = clean(entry.id());
        if (id.isBlank() || !id.matches("[a-z0-9_\\-.]+")) {
            errors.add(location + " id 只能包含小写字母、数字、_、-、.");
            return null;
        }
        String title = clean(entry.title());
        String description = clean(entry.description());
        String target = clean(entry.target());
        if (title.isBlank() || description.isBlank() || target.isBlank()) {
            errors.add(location + " title / description / target 不能为空");
            return null;
        }
        TaskType type = parseStableType(entry.type());
        if (type == null) {
            errors.add(location + " type 不受支持：" + entry.type());
            return null;
        }
        TaskCategory category = parseCategory(entry.category());
        if (category == null) {
            errors.add(location + " category 不受支持：" + entry.category());
            return null;
        }
        if (entry.amount() <= 0) {
            errors.add(location + " amount 必须大于 0");
            return null;
        }
        Integer reputation = null;
        if (entry.reputation() != null && !entry.reputation().isBlank()) {
            try {
                reputation = Integer.parseInt(entry.reputation().trim());
                if (reputation < 0) {
                    errors.add(location + " reputation 必须为非负整数");
                    return null;
                }
            } catch (NumberFormatException exception) {
                errors.add(location + " reputation 必须为空或非负整数");
                return null;
            }
        }

        TaskDefinition task = new TaskDefinition();
        task.id = id;
        task.title = title;
        task.description = description;
        task.type = type;
        task.category = category;
        task.target = target;
        task.amount = entry.amount();
        task.rewardPool = clean(entry.rewardPool());
        task.reputation = reputation;
        task.rewards = entry.directRewards() == null || entry.directRewards().isEmpty()
                ? null
                : entry.directRewards().stream()
                .map(BountyEditorSnapshot.RewardEntry::toDefinition)
                .toList();

        boolean hasDirectRewards = task.rewards != null && !task.rewards.isEmpty();
        if (!hasDirectRewards && task.rewardPool.isBlank()) {
            errors.add(location + " 需要 rewardPool，或保留已有 direct rewards");
            return null;
        }
        if (!hasDirectRewards
                && !BountyEditorSnapshotBuilder.rewardPoolExists(config, task.rewardPool)) {
            warnings.add(task.id + " 引用了不存在的 rewardPool：" + task.rewardPool);
        }
        addTargetWarning(task, warnings, registryManager);
        return task;
    }

    private static void addTargetWarning(
            TaskDefinition task,
            List<String> warnings,
            DynamicRegistryManager registryManager) {
        String target = clean(task.target);
        Identifier id = target.startsWith("#") ? null : Identifier.tryParse(target);
        boolean exists = switch (task.type) {
            case KILL_ENTITY -> id != null && Registries.ENTITY_TYPE.containsId(id);
            case MINE_BLOCK -> id != null && Registries.BLOCK.containsId(id);
            case SUBMIT_ITEM -> id != null && Registries.ITEM.containsId(id);
            case EXPLORE_BIOME -> id != null
                    && registryManager.getOrThrow(RegistryKeys.BIOME).containsId(id);
            case HARVEST_CROP -> HarvestCropRules.isSupportedTarget(target);
            case FISHING -> "#minecraft:fishes".equals(target) || "any".equals(target);
            case VILLAGER_TRADE -> "any".equals(target);
            default -> true;
        };
        if (!exists) {
            warnings.add(task.id + " 目标ID当前不存在或不稳定："
                    + target + "（" + BountyEditorSnapshotBuilder.typeName(task.type) + "）");
        }
    }

    private static TaskType parseStableType(String value) {
        return switch (clean(value)) {
            case "kill_entity" -> TaskType.KILL_ENTITY;
            case "mine_block" -> TaskType.MINE_BLOCK;
            case "harvest_crop" -> TaskType.HARVEST_CROP;
            case "submit_item" -> TaskType.SUBMIT_ITEM;
            case "fishing" -> TaskType.FISHING;
            case "explore_biome" -> TaskType.EXPLORE_BIOME;
            case "villager_trade" -> TaskType.VILLAGER_TRADE;
            default -> null;
        };
    }

    private static TaskCategory parseCategory(String value) {
        return switch (clean(value)) {
            case "combat" -> TaskCategory.COMBAT;
            case "mining" -> TaskCategory.MINING;
            case "farming" -> TaskCategory.FARMING;
            case "fishing" -> TaskCategory.FISHING;
            case "exploration" -> TaskCategory.EXPLORATION;
            case "submit" -> TaskCategory.SUBMIT;
            case "trade" -> TaskCategory.TRADE;
            case "challenge" -> TaskCategory.CHALLENGE;
            case "long_term" -> TaskCategory.LONG_TERM;
            case "flex" -> TaskCategory.FLEX;
            default -> null;
        };
    }

    private static BountyConfig copyEditableConfig(BountyConfig source) {
        BountyConfig copy = new BountyConfig();
        copy.schemaVersion = source.schemaVersion;
        copy.mode = source.mode;
        copy.rewardProfile = source.rewardProfile;
        copy.selection = source.selection;
        copy.rewardProfiles = source.rewardProfiles;
        copy.rewardPools = source.rewardPools;
        copy.settings = source.settings;
        copy.daily = source.daily;
        copy.weekly = source.weekly;
        return copy;
    }

    private static Map<String, RewardProfileDefinition> copyRewardProfilesWithActive(
            BountyConfig source,
            String activeRewardProfile,
            Map<String, RewardPoolDefinition> activeRewardPools) {
        Map<String, RewardProfileDefinition> profiles = new LinkedHashMap<>();
        if (source.rewardProfiles != null) {
            profiles.putAll(source.rewardProfiles);
        }
        profiles.put(activeRewardProfile,
                new RewardProfileDefinition(activeRewardPools));
        return profiles;
    }

    private static void writeCandidate(Path path, String serialized) throws IOException {
        try (Writer writer = Files.newBufferedWriter(
                path,
                StandardCharsets.UTF_8,
                StandardOpenOption.TRUNCATE_EXISTING)) {
            writer.write(serialized);
            writer.flush();
        }
    }

    private static void validateCandidate(
            Path path,
            BountyConfig expected,
            DynamicRegistryManager registryManager) throws IOException {
        BountyConfig validated = BountyConfig.readValidated(path);
        if (!validated.isCategoryPoolMode()
                || !validated.getSchemaVersion().equals(expected.getSchemaVersion())) {
            throw new IllegalArgumentException(
                    "candidate schema is outside the current editor mode");
        }
        assertTaskIdsUnchanged(
                "dailyPool", expected.getDailyCandidates(), validated.getDailyCandidates());
        assertTaskIdsUnchanged(
                "weeklyPool", expected.getWeeklyCandidates(), validated.getWeeklyCandidates());
        if (!validated.rewardPools.keySet().equals(expected.rewardPools.keySet())) {
            throw new IllegalArgumentException(
                    "candidate root reward pools did not survive validation");
        }
        RewardProfileDefinition expectedProfile =
                expected.rewardProfiles.get(expected.getRewardProfile());
        RewardProfileDefinition validatedProfile =
                validated.rewardProfiles.get(validated.getRewardProfile());
        Set<String> expectedPools = expectedProfile == null
                || expectedProfile.rewardPools == null
                ? Set.of() : expectedProfile.rewardPools.keySet();
        Set<String> validatedPools = validatedProfile == null
                || validatedProfile.rewardPools == null
                ? Set.of() : validatedProfile.rewardPools.keySet();
        if (!validatedPools.equals(expectedPools)) {
            throw new IllegalArgumentException(
                    "candidate profile reward pools did not survive validation");
        }

        validated.bindRuntimeRegistries(registryManager);
        assertTaskIdsUnchanged(
                "dailyPool runtime", expected.getDailyCandidates(), validated.getDailyCandidates());
        assertTaskIdsUnchanged(
                "weeklyPool runtime", expected.getWeeklyCandidates(), validated.getWeeklyCandidates());
    }

    private static void assertTaskIdsUnchanged(
            String section,
            List<TaskDefinition> expected,
            List<TaskDefinition> validated) {
        List<String> expectedIds = expected.stream().map(task -> task.id).toList();
        List<String> validatedIds = validated.stream().map(task -> task.id).toList();
        if (!validatedIds.equals(expectedIds)) {
            throw new IllegalArgumentException(
                    section + " contains tasks rejected by config validation");
        }
    }

    private static void deleteTemporary(Path path) {
        if (path == null) {
            return;
        }
        try {
            Files.deleteIfExists(path);
        } catch (IOException exception) {
            DailyBountyMod.LOGGER.warn("Could not delete temporary config file {}", path, exception);
        }
    }

    private static void reloadAfterSave(MinecraftServer server) {
        try {
            DailyBountyMod.reloadConfigStrict(server.getRegistryManager());
        } catch (IOException exception) {
            throw new IllegalStateException("strict config reload failed", exception);
        }
        BountyConfig config = DailyBountyMod.getConfig();
        BountyStateManager state = BountyStateManager.get(server);
        int repairedPlayers = state.refreshAndReconcileAllPlayers(server, config);
        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            BountyNotificationTracker.synchronizeCycles(
                    state.getOrCreatePlayer(player, config));
            FishingProgressTracker.resetBaseline(player);
            TradeProgressTracker.resetBaseline(player);
        }
        state.saveNow(server);
        DailyBountyMod.LOGGER.info(
                "Reloaded bounty editor config and repaired {} player selections.",
                repairedPlayers);
    }

    private static void send(
            ServerPlayerEntity player,
            BountyEditorSnapshot snapshot,
            String message) {
        ServerPlayNetworking.send(player, new EditorDataPayload(snapshot, message));
    }

    private static BountyEditorSnapshot buildSnapshot(ServerPlayerEntity player) {
        return BountyEditorSnapshotBuilder.build(
                DailyBountyMod.getConfig(),
                player.getEntityWorld().getServer().getRegistryManager());
    }

    private static String clean(String value) {
        return value == null ? "" : value.trim();
    }

    public record EditorDataPayload(BountyEditorSnapshot snapshot, String message)
            implements CustomPayload {
        public static final Id<EditorDataPayload> ID =
                new Id<>(Identifier.of(DailyBountyMod.MOD_ID, "bounty_editor_data"));
        public static final PacketCodec<RegistryByteBuf, EditorDataPayload> CODEC =
                CustomPayload.codecOf(
                        (payload, buf) -> {
                            payload.snapshot().write(buf);
                            buf.writeString(payload.message() == null ? "" : payload.message(), 4096);
                        },
                        buf -> new EditorDataPayload(
                                BountyEditorSnapshot.read(buf),
                                buf.readString(4096)));

        @Override
        public Id<? extends CustomPayload> getId() {
            return ID;
        }
    }

    public record RefreshPayload() implements CustomPayload {
        public static final Id<RefreshPayload> ID =
                new Id<>(Identifier.of(DailyBountyMod.MOD_ID, "bounty_editor_refresh"));
        public static final PacketCodec<RegistryByteBuf, RefreshPayload> CODEC =
                CustomPayload.codecOf((payload, buf) -> {
                }, buf -> new RefreshPayload());

        @Override
        public Id<? extends CustomPayload> getId() {
            return ID;
        }
    }

    public record SavePayload(
            List<BountyEditorSnapshot.TaskEntry> dailyTasks,
            List<BountyEditorSnapshot.TaskEntry> weeklyTasks,
            List<BountyEditorSnapshot.RewardPoolEntry> rootRewardPools,
            List<BountyEditorSnapshot.RewardPoolEntry> activeProfileRewardPools,
            String activeRewardProfileId)
            implements CustomPayload {
        public static final Id<SavePayload> ID =
                new Id<>(Identifier.of(DailyBountyMod.MOD_ID, "bounty_editor_save"));
        public static final PacketCodec<RegistryByteBuf, SavePayload> CODEC =
                CustomPayload.codecOf(
                        (payload, buf) -> {
                            writeTasks(buf, payload.dailyTasks());
                            writeTasks(buf, payload.weeklyTasks());
                            writeRewardPools(buf, payload.rootRewardPools());
                            writeRewardPools(buf, payload.activeProfileRewardPools());
                            buf.writeString(payload.activeRewardProfileId() == null
                                    ? "" : payload.activeRewardProfileId(), 256);
                        },
                        buf -> new SavePayload(
                                readTasks(buf),
                                readTasks(buf),
                                readRewardPools(buf),
                                readRewardPools(buf),
                                buf.readString(256)));

        @Override
        public Id<? extends CustomPayload> getId() {
            return ID;
        }

        private static void writeTasks(
                RegistryByteBuf buf,
                List<BountyEditorSnapshot.TaskEntry> tasks) {
            List<BountyEditorSnapshot.TaskEntry> safeTasks =
                    tasks == null ? List.of() : tasks;
            buf.writeVarInt(Math.min(512, safeTasks.size()));
            for (int index = 0; index < safeTasks.size() && index < 512; index++) {
                safeTasks.get(index).write(buf);
            }
        }

        private static List<BountyEditorSnapshot.TaskEntry> readTasks(
                RegistryByteBuf buf) {
            int count = Math.min(512, Math.max(0, buf.readVarInt()));
            List<BountyEditorSnapshot.TaskEntry> tasks = new ArrayList<>(count);
            for (int index = 0; index < count; index++) {
                tasks.add(BountyEditorSnapshot.TaskEntry.read(buf));
            }
            return tasks;
        }

        private static void writeRewardPools(
                RegistryByteBuf buf,
                List<BountyEditorSnapshot.RewardPoolEntry> pools) {
            List<BountyEditorSnapshot.RewardPoolEntry> safePools =
                    pools == null ? List.of() : pools;
            buf.writeVarInt(Math.min(256, safePools.size()));
            for (int index = 0; index < safePools.size() && index < 256; index++) {
                safePools.get(index).write(buf);
            }
        }

        private static List<BountyEditorSnapshot.RewardPoolEntry> readRewardPools(
                RegistryByteBuf buf) {
            int count = Math.min(256, Math.max(0, buf.readVarInt()));
            List<BountyEditorSnapshot.RewardPoolEntry> pools = new ArrayList<>(count);
            for (int index = 0; index < count; index++) {
                pools.add(BountyEditorSnapshot.RewardPoolEntry.read(buf));
            }
            return pools;
        }
    }
}
