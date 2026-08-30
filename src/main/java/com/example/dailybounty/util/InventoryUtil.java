package com.example.dailybounty.util;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Exact-item inventory operations used by submit_item tasks.
 *
 * <p>The first version intentionally compares only the item ID. Component/NBT
 * differences on stacks of the same item are ignored.</p>
 */
public final class InventoryUtil {
    private InventoryUtil() {
    }

    public static int count(ServerPlayer player, Item item) {
        Inventory inventory = player.getInventory();
        long total = 0;
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (!stack.isEmpty() && stack.is(item)) {
                total += stack.getCount();
            }
        }
        return (int) Math.min(Integer.MAX_VALUE, total);
    }

    /**
     * Removes up to {@code requested} matching items and returns the amount
     * removed. Every touched slot is snapshotted and restored if removal fails.
     */
    public static int remove(ServerPlayer player, Item item, int requested) {
        if (requested <= 0) {
            return 0;
        }

        Inventory inventory = player.getInventory();
        int toRemove = Math.min(requested, count(player, item));
        if (toRemove <= 0) {
            return 0;
        }

        List<SlotSnapshot> snapshots = new ArrayList<>();
        int remaining = toRemove;
        try {
            for (int slot = 0; slot < inventory.getContainerSize() && remaining > 0; slot++) {
                ItemStack stack = inventory.getItem(slot);
                if (stack.isEmpty() || !stack.is(item)) {
                    continue;
                }
                snapshots.add(new SlotSnapshot(slot, stack.copy()));
                int removed = Math.min(remaining, stack.getCount());
                stack.shrink(removed);
                if (stack.isEmpty()) {
                    inventory.setItem(slot, ItemStack.EMPTY);
                }
                remaining -= removed;
            }
            if (remaining != 0) {
                throw new IllegalStateException(
                        "Inventory changed while removing submitted items");
            }
            inventory.setChanged();
            player.containerMenu.broadcastChanges();
            return toRemove;
        } catch (RuntimeException exception) {
            for (SlotSnapshot snapshot : snapshots) {
                inventory.setItem(snapshot.slot(), snapshot.original().copy());
            }
            inventory.setChanged();
            player.containerMenu.broadcastChanges();
            throw exception;
        }
    }

    private record SlotSnapshot(int slot, ItemStack original) {
    }
}
