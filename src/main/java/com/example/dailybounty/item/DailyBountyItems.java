package com.example.dailybounty.item;

import com.example.dailybounty.DailyBountyMod;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;

/**
 * Registers Daily Bounty's real custom items.
 */
public final class DailyBountyItems {
    private static final Identifier BOUNTY_MANUAL_ID =
            Identifier.of(DailyBountyMod.MOD_ID, "bounty_manual");
    private static final Identifier BOUNTY_EDITOR_ID =
            Identifier.of(DailyBountyMod.MOD_ID, "bounty_editor");
    private static final RegistryKey<Item> BOUNTY_MANUAL_KEY =
            RegistryKey.of(RegistryKeys.ITEM, BOUNTY_MANUAL_ID);
    private static final RegistryKey<Item> BOUNTY_EDITOR_KEY =
            RegistryKey.of(RegistryKeys.ITEM, BOUNTY_EDITOR_ID);

    public static final Item BOUNTY_MANUAL = Registry.register(
            Registries.ITEM,
            BOUNTY_MANUAL_ID,
            new BountyManualItem(new Item.Settings()
                    .registryKey(BOUNTY_MANUAL_KEY)
                    .maxCount(1)));
    public static final Item BOUNTY_EDITOR = Registry.register(
            Registries.ITEM,
            BOUNTY_EDITOR_ID,
            new BountyEditorItem(new Item.Settings()
                    .registryKey(BOUNTY_EDITOR_KEY)
                    .maxCount(1)));

    private DailyBountyItems() {
    }

    public static void register() {
        ItemGroupEvents.modifyEntriesEvent(ItemGroups.TOOLS)
                .register(entries -> entries.add(BOUNTY_MANUAL));
    }

    public static boolean playerHasManual(ServerPlayerEntity player) {
        return player.getInventory().contains(
                stack -> stack.isOf(BOUNTY_MANUAL));
    }

    public static void giveManual(ServerPlayerEntity player) {
        player.getInventory().offerOrDrop(new ItemStack(BOUNTY_MANUAL));
    }

    public static void giveEditor(ServerPlayerEntity player) {
        player.getInventory().offerOrDrop(new ItemStack(BOUNTY_EDITOR));
    }
}
