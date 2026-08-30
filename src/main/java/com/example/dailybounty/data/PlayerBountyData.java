package com.example.dailybounty.data;

import com.example.dailybounty.config.BountyConfig;
import com.example.dailybounty.config.CategorySlot;
import com.example.dailybounty.config.TaskDefinition;
import com.example.dailybounty.reputation.ReputationService;
import com.example.dailybounty.task.TaskSelector;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;

/**
 * All persistent bounty data owned by one player.
 *
 * <p>New selection fields are optional when reading NBT, so worlds created by
 * the legacy fixed-task version retain their existing progress.</p>
 */
public final class PlayerBountyData {
    public static final int MAX_CLAIM_HISTORY = 50;
    private static final long TICKS_PER_HOUR = 1_000L;
    private static final long TICKS_PER_DAY = 24_000L;
    private static final long DAYS_PER_WEEK = 7L;

    private final UUID playerId;
    private final Map<String, TaskProgress> dailyProgress = new HashMap<>();
    private final Map<String, TaskProgress> weeklyProgress = new HashMap<>();
    private final List<String> selectedDailyTaskIds = new ArrayList<>();
    private final List<String> selectedWeeklyTaskIds = new ArrayList<>();
    private String lastDailyDate = "";
    private String lastWeeklyKey = "";
    private int selectedDailyCount;
    private int selectedWeeklyCount;
    private long dailyRerollCount;
    private long weeklyRerollCount;
    private boolean welcomeShown;
    private long reputationTotal;
    private long dailyCompletedTotal;
    private long weeklyCompletedTotal;
    private long totalCompleted;
    private long challengeCompletedTotal;
    private String lastKnownPlayerName = "";
    private final Map<String, Long> categoryCompletionCounts = new LinkedHashMap<>();
    private final List<ClaimHistoryEntry> claimHistory = new ArrayList<>();
    private boolean bountyNotifyEnabled = true;
    private String lastNotifiedDailyCycleKey = "";
    private String lastNotifiedWeeklyCycleKey = "";
    private long lastClaimableReminderMillis;
    private boolean bountyManualGranted;

    public PlayerBountyData(UUID playerId) {
        this.playerId = playerId;
    }

    public UUID getPlayerId() {
        return playerId;
    }

    public Map<String, TaskProgress> getDailyProgress() {
        return dailyProgress;
    }

    public Map<String, TaskProgress> getWeeklyProgress() {
        return weeklyProgress;
    }

    public List<String> getSelectedDailyTaskIds() {
        return List.copyOf(selectedDailyTaskIds);
    }

    public List<String> getSelectedWeeklyTaskIds() {
        return List.copyOf(selectedWeeklyTaskIds);
    }

    public String getLastDailyDate() {
        return lastDailyDate;
    }

    public String getLastWeeklyKey() {
        return lastWeeklyKey;
    }

    public boolean isWelcomeShown() {
        return welcomeShown;
    }

    public long getReputationTotal() {
        return reputationTotal;
    }

    public long getDailyCompletedTotal() {
        return dailyCompletedTotal;
    }

    public long getWeeklyCompletedTotal() {
        return weeklyCompletedTotal;
    }

    public long getTotalCompleted() {
        return totalCompleted;
    }

    public long getChallengeCompletedTotal() {
        return challengeCompletedTotal;
    }

    public String getLastKnownPlayerName() {
        return lastKnownPlayerName;
    }

    public Map<String, Long> getCategoryCompletionCounts() {
        return Map.copyOf(categoryCompletionCounts);
    }

    public List<ClaimHistoryEntry> getClaimHistory() {
        return List.copyOf(claimHistory);
    }

    public boolean isBountyNotifyEnabled() {
        return bountyNotifyEnabled;
    }

    public String getLastNotifiedDailyCycleKey() {
        return lastNotifiedDailyCycleKey;
    }

    public String getLastNotifiedWeeklyCycleKey() {
        return lastNotifiedWeeklyCycleKey;
    }

    public long getLastClaimableReminderMillis() {
        return lastClaimableReminderMillis;
    }

    public boolean isBountyManualGranted() {
        return bountyManualGranted;
    }

    public boolean setBountyNotifyEnabled(boolean enabled) {
        if (bountyNotifyEnabled == enabled) {
            return false;
        }
        bountyNotifyEnabled = enabled;
        return true;
    }

    public boolean synchronizeNotifiedCycleKeys() {
        return setNotifiedCycleKeys(lastDailyDate, lastWeeklyKey);
    }

    public boolean setNotifiedCycleKeys(String dailyKey, String weeklyKey) {
        String safeDailyKey = dailyKey == null ? "" : dailyKey;
        String safeWeeklyKey = weeklyKey == null ? "" : weeklyKey;
        boolean changed = !safeDailyKey.equals(lastNotifiedDailyCycleKey)
                || !safeWeeklyKey.equals(lastNotifiedWeeklyCycleKey);
        lastNotifiedDailyCycleKey = safeDailyKey;
        lastNotifiedWeeklyCycleKey = safeWeeklyKey;
        return changed;
    }

    public void markClaimableReminder(long timestampMillis) {
        lastClaimableReminderMillis = Math.max(0, timestampMillis);
    }

    public void markBountyManualGranted() {
        bountyManualGranted = true;
    }

    public boolean updateLastKnownPlayerName(String playerName) {
        String safeName = playerName == null ? "" : playerName;
        if (safeName.equals(lastKnownPlayerName)) {
            return false;
        }
        lastKnownPlayerName = safeName;
        return true;
    }

    public void recordClaim(
            long reputation, boolean weekly, String categoryKey) {
        long safeReputation = Math.max(0, reputation);
        String safeCategory = ReputationService.CATEGORY_KEYS.contains(categoryKey)
                ? categoryKey : "unknown";
        reputationTotal = safeAdd(reputationTotal, safeReputation);
        totalCompleted = safeAdd(totalCompleted, 1);
        if (weekly) {
            weeklyCompletedTotal = safeAdd(weeklyCompletedTotal, 1);
        } else {
            dailyCompletedTotal = safeAdd(dailyCompletedTotal, 1);
        }
        if ("challenge".equals(safeCategory)) {
            challengeCompletedTotal = safeAdd(challengeCompletedTotal, 1);
        }
        categoryCompletionCounts.merge(
                safeCategory, 1L, PlayerBountyData::safeAdd);
    }

    public void addClaimHistory(ClaimHistoryEntry entry) {
        if (entry == null) {
            return;
        }
        claimHistory.addFirst(entry);
        while (claimHistory.size() > MAX_CLAIM_HISTORY) {
            claimHistory.removeLast();
        }
    }

    public void markWelcomeShown() {
        welcomeShown = true;
    }

    /**
     * Refreshes expired periods and reconciles selections after config reload.
     *
     * @return true if persistent data changed
     */
    public boolean refreshAndReconcile(
            BountyConfig config, long timeOfDay, long selectionSalt) {
        String dailyKey = currentDailyKey(config.settings, timeOfDay);
        String weeklyKey = currentWeeklyKey(config.settings, timeOfDay);

        if (!config.isPoolMode()) {
            return refreshLegacy(config, dailyKey, weeklyKey);
        }

        boolean changed = false;
        boolean newDailyPeriod = !dailyKey.equals(lastDailyDate);
        boolean newWeeklyPeriod = !weeklyKey.equals(lastWeeklyKey);
        List<String> previousDailySelection = newDailyPeriod
                ? List.copyOf(selectedDailyTaskIds) : List.of();
        List<String> previousWeeklySelection = newWeeklyPeriod
                ? List.copyOf(selectedWeeklyTaskIds) : List.of();

        if (newDailyPeriod) {
            dailyProgress.clear();
            selectedDailyTaskIds.clear();
            selectedDailyCount = config.getDailySelectionCount();
            dailyRerollCount = 0;
            lastDailyDate = dailyKey;
            changed = true;
        }
        if (newWeeklyPeriod) {
            weeklyProgress.clear();
            selectedWeeklyTaskIds.clear();
            selectedWeeklyCount = config.getWeeklySelectionCount();
            weeklyRerollCount = 0;
            lastWeeklyKey = weeklyKey;
            changed = true;
        }

        boolean initializeDaily = selectedDailyCount <= 0;
        boolean initializeWeekly = selectedWeeklyCount <= 0;
        if (initializeDaily) {
            selectedDailyCount = config.getDailySelectionCount();
            changed = true;
        }
        if (initializeWeekly) {
            selectedWeeklyCount = config.getWeeklySelectionCount();
            changed = true;
        }

        List<TaskDefinition> dailyCandidates = config.getSelectableDailyCandidates(
                newDailyPeriod || initializeDaily);
        List<TaskDefinition> weeklyCandidates = config.getSelectableWeeklyCandidates(
                newWeeklyPeriod || initializeWeekly);

        changed |= reconcileSelection(
                selectedDailyTaskIds,
                dailyCandidates,
                selectedDailyCount,
                2,
                2,
                config.getDailySlots(),
                config.isCategoryPoolMode(),
                selectionSalt,
                dailyKey,
                config.getMode(),
                "daily",
                dailyRerollCount,
                newDailyPeriod || initializeDaily);
        if (newDailyPeriod) {
            ensureSelectionChanged(
                    selectedDailyTaskIds, previousDailySelection,
                    dailyCandidates, config.isCategoryPoolMode());
        }
        changed |= reconcileSelection(
                selectedWeeklyTaskIds,
                weeklyCandidates,
                selectedWeeklyCount,
                1,
                1,
                config.getWeeklySlots(),
                config.isCategoryPoolMode(),
                selectionSalt,
                weeklyKey,
                config.getMode(),
                "weekly",
                weeklyRerollCount,
                newWeeklyPeriod || initializeWeekly);
        if (newWeeklyPeriod) {
            ensureSelectionChanged(
                    selectedWeeklyTaskIds, previousWeeklySelection,
                    weeklyCandidates, config.isCategoryPoolMode());
        }

        changed |= reconcileMap(
                dailyProgress, selectedDefinitions(selectedDailyTaskIds, dailyCandidates));
        changed |= reconcileMap(
                weeklyProgress, selectedDefinitions(selectedWeeklyTaskIds, weeklyCandidates));
        return changed;
    }

    public void reset(
            BountyConfig config, long timeOfDay, long selectionSalt) {
        resetProfileState();
        lastDailyDate = currentDailyKey(config.settings, timeOfDay);
        lastWeeklyKey = currentWeeklyKey(config.settings, timeOfDay);

        if (config.isPoolMode()) {
            selectedDailyCount = config.getDailySelectionCount();
            selectedWeeklyCount = config.getWeeklySelectionCount();
            List<TaskDefinition> dailyCandidates =
                    config.getSelectableDailyCandidates(true);
            List<TaskDefinition> weeklyCandidates =
                    config.getSelectableWeeklyCandidates(true);
            reconcileSelection(
                    selectedDailyTaskIds, dailyCandidates, selectedDailyCount,
                    2, 2, config.getDailySlots(), config.isCategoryPoolMode(),
                    selectionSalt, lastDailyDate, config.getMode(), "daily",
                    dailyRerollCount, true);
            reconcileSelection(
                    selectedWeeklyTaskIds, weeklyCandidates, selectedWeeklyCount,
                    1, 1, config.getWeeklySlots(), config.isCategoryPoolMode(),
                    selectionSalt, lastWeeklyKey, config.getMode(), "weekly",
                    weeklyRerollCount, true);
            reconcileMap(
                    dailyProgress, selectedDefinitions(selectedDailyTaskIds, dailyCandidates));
            reconcileMap(
                    weeklyProgress, selectedDefinitions(selectedWeeklyTaskIds, weeklyCandidates));
        } else {
            reconcileMap(dailyProgress, config.getDailyCandidates());
            reconcileMap(weeklyProgress, config.getWeeklyCandidates());
        }
    }

    /**
     * Restores persistent profile fields to their pre-onboarding defaults.
     * Identity bookkeeping in {@code playerId} and {@code lastKnownPlayerName}
     * deliberately survives.
     */
    void resetProfileState() {
        dailyProgress.clear();
        weeklyProgress.clear();
        selectedDailyTaskIds.clear();
        selectedWeeklyTaskIds.clear();
        lastDailyDate = "";
        lastWeeklyKey = "";
        selectedDailyCount = 0;
        selectedWeeklyCount = 0;
        dailyRerollCount = 0;
        weeklyRerollCount = 0;
        welcomeShown = false;
        reputationTotal = 0;
        dailyCompletedTotal = 0;
        weeklyCompletedTotal = 0;
        totalCompleted = 0;
        challengeCompletedTotal = 0;
        categoryCompletionCounts.clear();
        claimHistory.clear();
        bountyNotifyEnabled = true;
        lastNotifiedDailyCycleKey = "";
        lastNotifiedWeeklyCycleKey = "";
        lastClaimableReminderMillis = 0;
        bountyManualGranted = false;
    }

    public void reroll(
            BountyConfig config, long selectionSalt,
            boolean rerollDaily, boolean rerollWeekly) {
        if (!config.isPoolMode()) {
            return;
        }
        if (rerollDaily) {
            List<String> previousSelection = List.copyOf(selectedDailyTaskIds);
            dailyRerollCount = nextRerollCount(dailyRerollCount);
            dailyProgress.clear();
            selectedDailyTaskIds.clear();
            if (selectedDailyCount <= 0) {
                selectedDailyCount = config.getDailySelectionCount();
            }
            List<TaskDefinition> candidates =
                    config.getSelectableDailyCandidates(true);
            reconcileSelection(
                    selectedDailyTaskIds, candidates, selectedDailyCount,
                    2, 2, config.getDailySlots(), config.isCategoryPoolMode(),
                    selectionSalt, lastDailyDate, config.getMode(), "daily",
                    dailyRerollCount, true);
            ensureSelectionChanged(
                    selectedDailyTaskIds, previousSelection, candidates,
                    config.isCategoryPoolMode());
            reconcileMap(
                    dailyProgress, selectedDefinitions(selectedDailyTaskIds, candidates));
        }
        if (rerollWeekly) {
            List<String> previousSelection = List.copyOf(selectedWeeklyTaskIds);
            weeklyRerollCount = nextRerollCount(weeklyRerollCount);
            weeklyProgress.clear();
            selectedWeeklyTaskIds.clear();
            if (selectedWeeklyCount <= 0) {
                selectedWeeklyCount = config.getWeeklySelectionCount();
            }
            List<TaskDefinition> candidates =
                    config.getSelectableWeeklyCandidates(true);
            reconcileSelection(
                    selectedWeeklyTaskIds, candidates, selectedWeeklyCount,
                    1, 1, config.getWeeklySlots(), config.isCategoryPoolMode(),
                    selectionSalt, lastWeeklyKey, config.getMode(), "weekly",
                    weeklyRerollCount, true);
            ensureSelectionChanged(
                    selectedWeeklyTaskIds, previousSelection, candidates,
                    config.isCategoryPoolMode());
            reconcileMap(
                    weeklyProgress, selectedDefinitions(selectedWeeklyTaskIds, candidates));
        }
    }

    public TaskProgress findProgress(String taskId) {
        TaskProgress dailyTask = dailyProgress.get(taskId);
        return dailyTask != null ? dailyTask : weeklyProgress.get(taskId);
    }

    private boolean refreshLegacy(
            BountyConfig config, String dailyKey, String weeklyKey) {
        boolean changed = false;
        if (!dailyKey.equals(lastDailyDate)) {
            dailyProgress.clear();
            dailyRerollCount = 0;
            lastDailyDate = dailyKey;
            changed = true;
        }
        if (!weeklyKey.equals(lastWeeklyKey)) {
            weeklyProgress.clear();
            weeklyRerollCount = 0;
            lastWeeklyKey = weeklyKey;
            changed = true;
        }
        changed |= reconcileMap(dailyProgress, config.getDailyCandidates());
        changed |= reconcileMap(weeklyProgress, config.getWeeklyCandidates());
        return changed;
    }

    private boolean reconcileSelection(
            List<String> selectedIds,
            List<TaskDefinition> candidates,
            int targetCount,
            int minimumKills,
            int minimumMines,
            List<CategorySlot> categorySlots,
            boolean categoryMode,
            long selectionSalt,
            String periodKey,
            String mode,
            String periodName,
            long rerollCount,
            boolean forceFill) {
        Set<String> validIds = new HashSet<>();
        for (TaskDefinition candidate : candidates) {
            validIds.add(candidate.id);
        }

        boolean removed = selectedIds.removeIf(id -> !validIds.contains(id));
        if (selectedIds.size() >= targetCount || (!forceFill && !removed && !selectedIds.isEmpty())) {
            return removed;
        }

        List<String> before = List.copyOf(selectedIds);
        List<String> filled = categoryMode
                ? TaskSelector.fillCategorySelection(
                        candidates,
                        selectedIds,
                        targetCount,
                        categorySlots,
                        selectionSalt,
                        playerId,
                        periodKey,
                        mode,
                        periodName,
                        rerollCount)
                : TaskSelector.fillSelection(
                        candidates,
                        selectedIds,
                        targetCount,
                        minimumKills,
                        minimumMines,
                        selectionSalt,
                        playerId,
                        periodKey,
                        mode,
                        periodName,
                        rerollCount);
        selectedIds.clear();
        selectedIds.addAll(filled);
        return removed || !before.equals(selectedIds);
    }

    private static long nextRerollCount(long current) {
        return current == Long.MAX_VALUE ? 1 : current + 1;
    }

    /**
     * A different seed may still produce the same set by chance. When a
     * compatible alternative exists, replace one task so a new cycle or an
     * explicit reroll is observably different without changing its quotas.
     */
    private static void ensureSelectionChanged(
            List<String> selectedIds,
            List<String> previousIds,
            List<TaskDefinition> candidates,
            boolean categoryMode) {
        if (selectedIds.isEmpty()
                || !new HashSet<>(selectedIds).equals(new HashSet<>(previousIds))) {
            return;
        }

        Map<String, TaskDefinition> byId = new LinkedHashMap<>();
        for (TaskDefinition candidate : candidates) {
            byId.put(candidate.id, candidate);
        }
        Set<String> selectedSet = new HashSet<>(selectedIds);
        for (int index = selectedIds.size() - 1; index >= 0; index--) {
            TaskDefinition selected = byId.get(selectedIds.get(index));
            if (selected == null) {
                continue;
            }
            TaskDefinition replacement = candidates.stream()
                    .filter(candidate -> categoryMode
                            ? candidate.category == selected.category
                            : candidate.type == selected.type)
                    .filter(candidate -> !selectedSet.contains(candidate.id))
                    .sorted((left, right) -> left.id.compareTo(right.id))
                    .findFirst()
                    .orElse(null);
            if (replacement != null) {
                selectedIds.set(index, replacement.id);
                return;
            }
        }
    }

    private static List<TaskDefinition> selectedDefinitions(
            List<String> selectedIds, List<TaskDefinition> candidates) {
        Map<String, TaskDefinition> byId = new LinkedHashMap<>();
        for (TaskDefinition candidate : candidates) {
            byId.put(candidate.id, candidate);
        }
        List<TaskDefinition> result = new ArrayList<>();
        for (String selectedId : selectedIds) {
            TaskDefinition definition = byId.get(selectedId);
            if (definition != null) {
                result.add(definition);
            }
        }
        return result;
    }

    private static boolean reconcileMap(
            Map<String, TaskProgress> progress, Iterable<TaskDefinition> definitions) {
        Set<String> validIds = new HashSet<>();
        boolean changed = false;
        for (TaskDefinition definition : definitions) {
            validIds.add(definition.id);
            TaskProgress existing = progress.get(definition.id);
            if (existing == null) {
                progress.put(definition.id, new TaskProgress(definition.id));
                changed = true;
            } else {
                int oldProgress = existing.getProgress();
                boolean oldCompleted = existing.isCompleted();
                existing.reconcile(definition.amount);
                changed |= oldProgress != existing.getProgress()
                        || oldCompleted != existing.isCompleted();
            }
        }
        changed |= progress.keySet().removeIf(id -> !validIds.contains(id));
        return changed;
    }

    private static String currentDailyKey(
            BountyConfig.RefreshSettings settings, long timeOfDay) {
        long refreshOffset = settings.dailyRefreshHour * TICKS_PER_HOUR;
        return "world-day-"
                + Math.floorDiv(timeOfDay - refreshOffset, TICKS_PER_DAY);
    }

    private static String currentWeeklyKey(
            BountyConfig.RefreshSettings settings, long timeOfDay) {
        long refreshDayOffset = settings.weeklyDay().getValue() - 1L;
        long refreshOffset = refreshDayOffset * TICKS_PER_DAY
                + settings.weeklyRefreshHour * TICKS_PER_HOUR;
        return "world-week-" + Math.floorDiv(
                timeOfDay - refreshOffset, TICKS_PER_DAY * DAYS_PER_WEEK);
    }

    CompoundTag toNbt() {
        CompoundTag nbt = new CompoundTag();
        nbt.store("PlayerId", UUIDUtil.AUTHLIB_CODEC, playerId);
        nbt.putString("LastDailyDate", lastDailyDate);
        nbt.putString("LastWeeklyKey", lastWeeklyKey);
        nbt.putInt("SelectedDailyCount", selectedDailyCount);
        nbt.putInt("SelectedWeeklyCount", selectedWeeklyCount);
        nbt.putLong("DailyRerollCount", dailyRerollCount);
        nbt.putLong("WeeklyRerollCount", weeklyRerollCount);
        nbt.putBoolean("WelcomeShown", welcomeShown);
        nbt.putLong("ReputationTotal", reputationTotal);
        nbt.putLong("DailyCompletedTotal", dailyCompletedTotal);
        nbt.putLong("WeeklyCompletedTotal", weeklyCompletedTotal);
        nbt.putLong("TotalCompleted", totalCompleted);
        nbt.putLong("ChallengeCompletedTotal", challengeCompletedTotal);
        nbt.putString("LastKnownPlayerName", lastKnownPlayerName);
        CompoundTag categoryCounts = new CompoundTag();
        for (String category : ReputationService.CATEGORY_KEYS) {
            categoryCounts.putLong(
                    category, categoryCompletionCounts.getOrDefault(category, 0L));
        }
        nbt.put("CategoryCompletionCounts", categoryCounts);
        ListTag history = new ListTag();
        for (ClaimHistoryEntry entry : claimHistory) {
            history.add(entry.toNbt());
        }
        nbt.put("ClaimHistory", history);
        nbt.putBoolean("BountyNotifyEnabled", bountyNotifyEnabled);
        nbt.putString(
                "LastNotifiedDailyCycleKey", lastNotifiedDailyCycleKey);
        nbt.putString(
                "LastNotifiedWeeklyCycleKey", lastNotifiedWeeklyCycleKey);
        nbt.putLong(
                "LastClaimableReminderMillis", lastClaimableReminderMillis);
        nbt.putBoolean("BountyManualGranted", bountyManualGranted);
        nbt.put("SelectedDailyTaskIds", writeStrings(selectedDailyTaskIds));
        nbt.put("SelectedWeeklyTaskIds", writeStrings(selectedWeeklyTaskIds));
        nbt.put("DailyProgress", writeProgress(dailyProgress));
        nbt.put("WeeklyProgress", writeProgress(weeklyProgress));
        return nbt;
    }

    static PlayerBountyData fromNbt(CompoundTag nbt) {
        PlayerBountyData data = new PlayerBountyData(
                nbt.read("PlayerId", UUIDUtil.AUTHLIB_CODEC).orElseThrow());
        data.lastDailyDate = nbt.getStringOr("LastDailyDate", "");
        data.lastWeeklyKey = nbt.getStringOr("LastWeeklyKey", "");
        data.selectedDailyCount = nbt.getIntOr("SelectedDailyCount", 0);
        data.selectedWeeklyCount = nbt.getIntOr("SelectedWeeklyCount", 0);
        data.dailyRerollCount = nbt.getLongOr("DailyRerollCount", 0L);
        data.weeklyRerollCount = nbt.getLongOr("WeeklyRerollCount", 0L);
        data.welcomeShown = nbt.getBooleanOr("WelcomeShown", false);
        data.reputationTotal = Math.max(0L, nbt.getLongOr("ReputationTotal", 0L));
        data.dailyCompletedTotal = Math.max(
                0L, nbt.getLongOr("DailyCompletedTotal", 0L));
        data.weeklyCompletedTotal = Math.max(
                0L, nbt.getLongOr("WeeklyCompletedTotal", 0L));
        data.totalCompleted = Math.max(0L, nbt.getLongOr("TotalCompleted", 0L));
        data.challengeCompletedTotal = Math.max(
                0L, nbt.getLongOr("ChallengeCompletedTotal", 0L));
        data.lastKnownPlayerName = nbt.getStringOr("LastKnownPlayerName", "");
        CompoundTag categoryCounts =
                nbt.getCompoundOrEmpty("CategoryCompletionCounts");
        for (String key : categoryCounts.keySet()) {
            long count = categoryCounts.getLongOr(key, 0L);
            if (count > 0 && ReputationService.CATEGORY_KEYS.contains(key)) {
                data.categoryCompletionCounts.put(key, count);
            }
        }
        ListTag history = nbt.getListOrEmpty("ClaimHistory");
        for (int index = 0;
             index < history.size() && index < MAX_CLAIM_HISTORY;
             index++) {
            CompoundTag historyNbt = history.getCompound(index).orElse(null);
            if (historyNbt == null) {
                continue;
            }
            ClaimHistoryEntry entry =
                    ClaimHistoryEntry.fromNbt(historyNbt);
            if (!entry.taskId().isBlank() || !entry.taskTitle().isBlank()) {
                data.claimHistory.add(entry);
            }
        }
        data.bountyNotifyEnabled = !nbt.contains("BountyNotifyEnabled")
                || nbt.getBoolean("BountyNotifyEnabled").orElse(false);
        data.lastNotifiedDailyCycleKey =
                nbt.getStringOr("LastNotifiedDailyCycleKey", "");
        data.lastNotifiedWeeklyCycleKey =
                nbt.getStringOr("LastNotifiedWeeklyCycleKey", "");
        data.lastClaimableReminderMillis = Math.max(
                0L, nbt.getLongOr("LastClaimableReminderMillis", 0L));
        data.bountyManualGranted = nbt.getBooleanOr("BountyManualGranted", false);
        readStrings(
                nbt.getListOrEmpty("SelectedDailyTaskIds"),
                data.selectedDailyTaskIds);
        readStrings(
                nbt.getListOrEmpty("SelectedWeeklyTaskIds"),
                data.selectedWeeklyTaskIds);
        readProgress(
                nbt.getListOrEmpty("DailyProgress"),
                data.dailyProgress);
        readProgress(
                nbt.getListOrEmpty("WeeklyProgress"),
                data.weeklyProgress);
        return data;
    }

    private static ListTag writeStrings(List<String> values) {
        ListTag list = new ListTag();
        for (String value : values) {
            list.add(StringTag.valueOf(value));
        }
        return list;
    }

    private static void readStrings(ListTag list, List<String> target) {
        for (int index = 0; index < list.size(); index++) {
            String value = list.getStringOr(index, "");
            if (!value.isBlank() && !target.contains(value)) {
                target.add(value);
            }
        }
    }

    private static ListTag writeProgress(Map<String, TaskProgress> progress) {
        ListTag list = new ListTag();
        progress.values().stream()
                .sorted((left, right) -> left.getTaskId().compareTo(right.getTaskId()))
                .forEach(entry -> list.add(entry.toNbt()));
        return list;
    }

    private static void readProgress(
            ListTag list, Map<String, TaskProgress> target) {
        for (int index = 0; index < list.size(); index++) {
            CompoundTag progressNbt = list.getCompound(index).orElse(null);
            if (progressNbt == null) {
                continue;
            }
            TaskProgress progress = TaskProgress.fromNbt(progressNbt);
            if (!progress.getTaskId().isBlank()) {
                target.put(progress.getTaskId(), progress);
            }
        }
    }

    private static long safeAdd(long left, long right) {
        if (right <= 0) {
            return left;
        }
        return left > Long.MAX_VALUE - right ? Long.MAX_VALUE : left + right;
    }
}
