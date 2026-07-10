package com.example.dailybounty.util;

import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;

import java.util.ArrayList;
import java.util.List;

/**
 * Exact-item inventory operations used by submit_item tasks.
 *
 * <p>The first version intentionally compares only the item ID. Component/NBT
 * differences on stacks of the same item are ignored.</p>
 */
public final class InventoryUtil {
    private InventoryUtil() {
    }

    public static int count(ServerPlayerEntity player, Item item) {
        PlayerInventory inventory = player.getInventory();
        long total = 0;
        for (int slot = 0; slot < inventory.size(); slot++) {
            ItemStack stack = inventory.getStack(slot);
            if (!stack.isEmpty() && stack.isOf(item)) {
                total += stack.getCount();
            }
        }
        return (int) Math.min(Integer.MAX_VALUE, total);
    }

    /**
     * Removes up to {@code requested} matching items and returns the amount
     * removed. Every touched slot is snapshotted and restored if removal fails.
     */
    public static int remove(ServerPlayerEntity player, Item item, int requested) {
        if (requested <= 0) {
            return 0;
        }

        PlayerInventory inventory = player.getInventory();
        int toRemove = Math.min(requested, count(player, item));
        if (toRemove <= 0) {
            return 0;
        }

        List<SlotSnapshot> snapshots = new ArrayList<>();
        int remaining = toRemove;
        try {
            for (int slot = 0; slot < inventory.size() && remaining > 0; slot++) {
                ItemStack stack = inventory.getStack(slot);
                if (stack.isEmpty() || !stack.isOf(item)) {
                    continue;
                }
                snapshots.add(new SlotSnapshot(slot, stack.copy()));
                int removed = Math.min(remaining, stack.getCount());
                stack.decrement(removed);
                if (stack.isEmpty()) {
                    inventory.setStack(slot, ItemStack.EMPTY);
                }
                remaining -= removed;
            }
            if (remaining != 0) {
                throw new IllegalStateException(
                        "Inventory changed while removing submitted items");
            }
            inventory.markDirty();
            player.currentScreenHandler.sendContentUpdates();
            return toRemove;
        } catch (RuntimeException exception) {
            for (SlotSnapshot snapshot : snapshots) {
                inventory.setStack(snapshot.slot(), snapshot.original().copy());
            }
            inventory.markDirty();
            player.currentScreenHandler.sendContentUpdates();
            throw exception;
        }
    }

    private record SlotSnapshot(int slot, ItemStack original) {
    }
}
