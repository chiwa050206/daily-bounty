package com.example.dailybounty.task;

import com.example.dailybounty.DailyBountyMod;
import com.example.dailybounty.config.CategorySlot;
import com.example.dailybounty.config.TaskDefinition;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.UUID;

/**
 * Deterministically fills a player's task selection while preserving all
 * retained, still-valid task IDs.
 */
public final class TaskSelector {
    private TaskSelector() {
    }

    public static List<String> fillSelection(
            List<TaskDefinition> candidates,
            List<String> retainedIds,
            int targetCount,
            int minimumKills,
            int minimumMines,
            long selectionSalt,
            UUID playerId,
            String periodKey,
            String mode,
            String periodName,
            long rerollCount) {
        List<String> result = new ArrayList<>(retainedIds);
        Set<String> selected = new HashSet<>(retainedIds);
        List<TaskDefinition> shuffled = new ArrayList<>(candidates);
        shuffled.sort((left, right) -> left.id.compareTo(right.id));
        Collections.shuffle(shuffled, new Random(seed(
                selectionSalt, playerId, periodKey, mode, periodName, rerollCount)));

        int killCount = countType(result, candidates, TaskType.KILL_ENTITY);
        int mineCount = countType(result, candidates, TaskType.MINE_BLOCK);

        killCount += addType(
                shuffled, result, selected, TaskType.KILL_ENTITY,
                Math.min(minimumKills, targetCount) - killCount, targetCount);
        mineCount += addType(
                shuffled, result, selected, TaskType.MINE_BLOCK,
                Math.min(minimumMines, targetCount) - mineCount, targetCount);

        for (TaskDefinition candidate : shuffled) {
            if (result.size() >= targetCount) {
                break;
            }
            if (selected.add(candidate.id)) {
                result.add(candidate.id);
            }
        }

        if (result.size() < targetCount) {
            DailyBountyMod.LOGGER.warn(
                    "Only {} of {} requested {} tasks could be selected for player {}",
                    result.size(), targetCount, periodName, playerId);
        }
        return result;
    }

    /**
     * Schema v3 selection. Ordered category slots are filled first; any
     * missing quota and explicit flex capacity are filled from every remaining
     * valid candidate using the same deterministic shuffle.
     */
    public static List<String> fillCategorySelection(
            List<TaskDefinition> candidates,
            List<String> retainedIds,
            int targetCount,
            List<CategorySlot> slots,
            long selectionSalt,
            UUID playerId,
            String periodKey,
            String mode,
            String periodName,
            long rerollCount) {
        List<String> result = new ArrayList<>(retainedIds);
        Set<String> selected = new HashSet<>(retainedIds);
        List<TaskDefinition> shuffled = shuffled(
                candidates, selectionSalt, playerId, periodKey,
                mode, periodName, rerollCount);
        Map<TaskCategory, Integer> requested = new EnumMap<>(TaskCategory.class);

        for (CategorySlot slot : slots) {
            if (result.size() >= targetCount || slot.category == TaskCategory.FLEX) {
                continue;
            }
            int requestedCount = requested.merge(
                    slot.category, slot.count, Integer::sum);
            int present = countCategory(result, candidates, slot.category);
            int needed = Math.max(0, requestedCount - present);
            for (TaskDefinition candidate : shuffled) {
                if (result.size() >= targetCount || needed <= 0) {
                    break;
                }
                if (candidate.category == slot.category
                        && selected.add(candidate.id)) {
                    result.add(candidate.id);
                    needed--;
                }
            }
        }

        // Explicit flex slots and category shortages share the same safe
        // fallback: every unselected runtime-valid candidate.
        for (TaskDefinition candidate : shuffled) {
            if (result.size() >= targetCount) {
                break;
            }
            if (selected.add(candidate.id)) {
                result.add(candidate.id);
            }
        }

        warnIfShort(result, targetCount, periodName, playerId);
        return result;
    }

    private static int addType(
            List<TaskDefinition> candidates,
            List<String> result,
            Set<String> selected,
            TaskType type,
            int needed,
            int targetCount) {
        if (needed <= 0) {
            return 0;
        }
        int added = 0;
        for (TaskDefinition candidate : candidates) {
            if (result.size() >= targetCount || added >= needed) {
                break;
            }
            if (candidate.type == type && selected.add(candidate.id)) {
                result.add(candidate.id);
                added++;
            }
        }
        return added;
    }

    private static int countType(
            List<String> selectedIds,
            List<TaskDefinition> candidates,
            TaskType type) {
        Set<String> typeIds = new HashSet<>();
        for (TaskDefinition candidate : candidates) {
            if (candidate.type == type) {
                typeIds.add(candidate.id);
            }
        }
        int count = 0;
        for (String selectedId : selectedIds) {
            if (typeIds.contains(selectedId)) {
                count++;
            }
        }
        return count;
    }

    private static int countCategory(
            List<String> selectedIds,
            List<TaskDefinition> candidates,
            TaskCategory category) {
        Set<String> categoryIds = new HashSet<>();
        for (TaskDefinition candidate : candidates) {
            if (candidate.category == category) {
                categoryIds.add(candidate.id);
            }
        }
        int count = 0;
        for (String selectedId : selectedIds) {
            if (categoryIds.contains(selectedId)) {
                count++;
            }
        }
        return count;
    }

    private static List<TaskDefinition> shuffled(
            List<TaskDefinition> candidates,
            long selectionSalt,
            UUID playerId,
            String periodKey,
            String mode,
            String periodName,
            long rerollCount) {
        List<TaskDefinition> shuffled = new ArrayList<>(candidates);
        shuffled.sort((left, right) -> left.id.compareTo(right.id));
        Collections.shuffle(shuffled, new Random(seed(
                selectionSalt, playerId, periodKey,
                mode, periodName, rerollCount)));
        return shuffled;
    }

    private static void warnIfShort(
            List<String> result, int targetCount,
            String periodName, UUID playerId) {
        if (result.size() < targetCount) {
            DailyBountyMod.LOGGER.warn(
                    "Only {} of {} requested {} tasks could be selected for player {}",
                    result.size(), targetCount, periodName, playerId);
        }
    }

    private static long seed(
            long salt, UUID playerId, String periodKey, String mode,
            String periodName, long rerollCount) {
        long value = salt ^ playerId.getMostSignificantBits() ^ playerId.getLeastSignificantBits();
        value = fnv1a(value, periodKey);
        value = fnv1a(value, mode);
        value = fnv1a(value, periodName);
        // Preserve the pre-reroll selection seed for old saves and new periods.
        return rerollCount == 0
                ? value
                : fnv1a(value, Long.toUnsignedString(rerollCount));
    }

    private static long fnv1a(long initial, String text) {
        long hash = initial ^ 0xcbf29ce484222325L;
        for (byte value : text.getBytes(StandardCharsets.UTF_8)) {
            hash ^= value & 0xffL;
            hash *= 0x100000001b3L;
        }
        return hash;
    }
}
