package com.example.dailybounty.event;

import com.example.dailybounty.DailyBountyMod;
import com.example.dailybounty.config.TaskDefinition;
import com.example.dailybounty.data.BountyStateManager;
import com.example.dailybounty.data.PlayerBountyData;
import com.example.dailybounty.item.DailyBountyItems;
import com.example.dailybounty.task.TaskService;
import com.example.dailybounty.task.TaskType;
import com.example.dailybounty.util.TextUtil;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Experimental, mixin-free adapters for task types without a Fabric event in
 * 1.21.1. These task types are not included in the 1.0.0 default config.
 *
 * <p>Inventory totals and vanilla crafted-item statistics are sampled once per
 * second. The first sample is a baseline, so joining or restarting never
 * grants progress for items the player already owns.</p>
 */
public final class InventoryProgressTracker {
    private static final Map<UUID, Snapshot> SNAPSHOTS = new HashMap<>();
    private static int tickCounter;

    private InventoryProgressTracker() {
    }

    public static void resetBaseline(ServerPlayer player) {
        SNAPSHOTS.put(player.getUUID(), createSnapshot(player));
    }

    public static void register() {
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            ServerPlayer player = handler.getPlayer();
            BountyStateManager state = BountyStateManager.get(server);
            PlayerBountyData data =
                    state.getOrCreatePlayer(player, DailyBountyMod.getConfig());
            boolean saveData = false;
            if (!data.isBountyManualGranted()) {
                if (!DailyBountyItems.playerHasManual(player)) {
                    DailyBountyItems.giveManual(player);
                }
                data.markBountyManualGranted();
                saveData = true;
            }
            if (!data.isWelcomeShown()) {
                player.displayClientMessage(TextUtil.info(
                        "已启用。推荐右键使用悬赏手册，或输入 /bounty gui；"
                                + "/bounty board 仍可使用。"), false);
                data.markWelcomeShown();
                saveData = true;
            }
            if (saveData) {
                state.saveNow(server);
            }
            resetBaseline(player);
        });
        ServerPlayConnectionEvents.DISCONNECT.register(
                (handler, server) -> SNAPSHOTS.remove(handler.getPlayer().getUUID()));

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            if (++tickCounter < 20) {
                return;
            }
            tickCounter = 0;

            Set<UUID> online = new HashSet<>();
            for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                online.add(player.getUUID());
                // This also initializes persistent task data for first-time players.
                BountyStateManager.get(server).getOrCreatePlayer(player, DailyBountyMod.getConfig());
                sample(player);
            }
            SNAPSHOTS.keySet().removeIf(id -> !online.contains(id));
        });
    }

    private static void sample(ServerPlayer player) {
        Map<Identifier, Integer> currentInventory = inventoryTotals(player);
        Snapshot previous = SNAPSHOTS.get(player.getUUID());
        Set<Item> craftedTargets = configuredCraftTargets();

        if (previous == null) {
            SNAPSHOTS.put(player.getUUID(), createSnapshot(player));
            return;
        }

        for (Map.Entry<Identifier, Integer> entry : currentInventory.entrySet()) {
            int increase = entry.getValue() - previous.inventory.getOrDefault(entry.getKey(), 0);
            if (increase > 0 && BuiltInRegistries.ITEM.containsKey(entry.getKey())) {
                TaskService.onItemCollected(player, BuiltInRegistries.ITEM.getValue(entry.getKey()), increase);
            }
        }

        Map<Identifier, Integer> currentCrafted = craftedStats(player, craftedTargets);
        for (Map.Entry<Identifier, Integer> entry : currentCrafted.entrySet()) {
            Integer oldValue = previous.crafted.get(entry.getKey());
            if (oldValue == null) {
                continue; // A task added by reload starts from this new baseline.
            }
            int increase = entry.getValue() - oldValue;
            if (increase > 0 && BuiltInRegistries.ITEM.containsKey(entry.getKey())) {
                TaskService.onItemCrafted(player, BuiltInRegistries.ITEM.getValue(entry.getKey()), increase);
            }
        }

        previous.inventory = currentInventory;
        previous.crafted = currentCrafted;
    }

    private static Snapshot createSnapshot(ServerPlayer player) {
        return new Snapshot(
                inventoryTotals(player),
                craftedStats(player, configuredCraftTargets())
        );
    }

    private static Map<Identifier, Integer> inventoryTotals(ServerPlayer player) {
        Map<Identifier, Integer> totals = new HashMap<>();
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (!stack.isEmpty()) {
                totals.merge(BuiltInRegistries.ITEM.getKey(stack.getItem()), stack.getCount(), Integer::sum);
            }
        }
        return totals;
    }

    private static Set<Item> configuredCraftTargets() {
        Set<Item> items = new HashSet<>();
        for (TaskDefinition task : DailyBountyMod.getConfig().allTasks()) {
            if (task.type != TaskType.CRAFT_ITEM) {
                continue;
            }
            if (task.target.startsWith("#")) {
                String tagId = task.target.substring(1);
                net.minecraft.tags.TagKey<Item> tag = net.minecraft.tags.TagKey.create(
                        net.minecraft.core.registries.Registries.ITEM, Identifier.parse(tagId));
                BuiltInRegistries.ITEM.listElements()
                        .filter(entry -> entry.is(tag))
                        .map(entry -> entry.value())
                        .forEach(items::add);
            } else {
                Identifier id = Identifier.tryParse(task.target);
                if (id != null && BuiltInRegistries.ITEM.containsKey(id)) {
                    items.add(BuiltInRegistries.ITEM.getValue(id));
                }
            }
        }
        return items;
    }

    private static Map<Identifier, Integer> craftedStats(ServerPlayer player,
                                                         Set<Item> targets) {
        Map<Identifier, Integer> values = new HashMap<>();
        for (Item item : targets) {
            values.put(BuiltInRegistries.ITEM.getKey(item),
                    player.getStats().getValue(Stats.ITEM_CRAFTED, item));
        }
        return values;
    }

    private static final class Snapshot {
        private Map<Identifier, Integer> inventory;
        private Map<Identifier, Integer> crafted;

        private Snapshot(Map<Identifier, Integer> inventory,
                         Map<Identifier, Integer> crafted) {
            this.inventory = inventory;
            this.crafted = crafted;
        }
    }
}
