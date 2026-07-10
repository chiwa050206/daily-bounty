package com.example.dailybounty.reputation;

import com.example.dailybounty.config.TaskDefinition;
import com.example.dailybounty.task.TaskCategory;

import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Pure reputation rules and display ranks. Reputation is display-only and
 * cannot be spent.
 */
public final class ReputationService {
    public static final List<String> CATEGORY_KEYS = List.of(
            "combat", "mining", "farming", "fishing", "exploration",
            "submit", "trade", "challenge", "long_term", "flex", "unknown");

    private static final Map<String, String> CATEGORY_NAMES = Map.ofEntries(
            Map.entry("combat", "战斗"),
            Map.entry("mining", "采集"),
            Map.entry("farming", "农业"),
            Map.entry("fishing", "钓鱼"),
            Map.entry("exploration", "探索"),
            Map.entry("submit", "上交"),
            Map.entry("trade", "交易"),
            Map.entry("challenge", "挑战"),
            Map.entry("long_term", "长期"),
            Map.entry("flex", "通用"),
            Map.entry("unknown", "其他"));

    private static final List<RankThreshold> RANKS = List.of(
            new RankThreshold(0, "新手悬赏者"),
            new RankThreshold(100, "铁牌悬赏者"),
            new RankThreshold(300, "银牌悬赏者"),
            new RankThreshold(700, "金牌悬赏者"),
            new RankThreshold(1500, "钻石牌悬赏者"),
            new RankThreshold(3000, "传奇悬赏者"));

    private ReputationService() {
    }

    public static int reputationFor(TaskDefinition task, boolean weekly) {
        if (task.reputation != null && task.reputation >= 0) {
            return task.reputation;
        }
        if (!weekly) {
            return 10;
        }
        TaskCategory category = task.category;
        if (category == TaskCategory.CHALLENGE) {
            return 75;
        }
        if (category == TaskCategory.LONG_TERM) {
            return 45;
        }
        return 35;
    }

    public static String categoryKey(TaskDefinition task) {
        if (task.categoryExplicit && task.category != null) {
            return task.category.name().toLowerCase(Locale.ROOT);
        }
        return switch (task.type) {
            case KILL_ENTITY -> "combat";
            case MINE_BLOCK -> "mining";
            case HARVEST_CROP -> "farming";
            case SUBMIT_ITEM -> "submit";
            case FISHING -> "fishing";
            case EXPLORE_BIOME -> "exploration";
            case VILLAGER_TRADE -> "trade";
            case COLLECT_ITEM, CRAFT_ITEM -> "unknown";
        };
    }

    public static String categoryName(String categoryKey) {
        return CATEGORY_NAMES.getOrDefault(categoryKey, "其他");
    }

    public static RankInfo rankFor(long reputation) {
        long safeReputation = Math.max(0, reputation);
        RankThreshold current = RANKS.getFirst();
        RankThreshold next = null;
        for (RankThreshold rank : RANKS) {
            if (safeReputation >= rank.minimum()) {
                current = rank;
            } else {
                next = rank;
                break;
            }
        }
        return new RankInfo(
                current.title(),
                current.minimum(),
                next == null ? null : next.title(),
                next == null ? 0 : next.minimum());
    }

    public record RankInfo(
            String title,
            long minimum,
            String nextTitle,
            long nextMinimum) {
        public boolean isHighest() {
            return nextTitle == null;
        }

        public long remaining(long reputation) {
            return isHighest() ? 0 : Math.max(0, nextMinimum - reputation);
        }
    }

    private record RankThreshold(long minimum, String title) {
    }
}
