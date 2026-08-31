package com.example.dailybounty.item;

import com.example.dailybounty.DailyBountyMod;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Registers Daily Bounty's real custom items.
 */
public final class DailyBountyItems {
    private static final Identifier BOUNTY_MANUAL_ID =
            Identifier.fromNamespaceAndPath(DailyBountyMod.MOD_ID, "bounty_manual");
    private static final Identifier BOUNTY_EDITOR_ID =
            Identifier.fromNamespaceAndPath(DailyBountyMod.MOD_ID, "bounty_editor");
    private static final ResourceKey<Item> BOUNTY_MANUAL_KEY =
            ResourceKey.create(Registries.ITEM, BOUNTY_MANUAL_ID);
    private static final ResourceKey<Item> BOUNTY_EDITOR_KEY =
            ResourceKey.create(Registries.ITEM, BOUNTY_EDITOR_ID);

    public static final Item BOUNTY_MANUAL = Registry.register(
            BuiltInRegistries.ITEM,
            BOUNTY_MANUAL_ID,
            new BountyManualItem(new Item.Properties()
                    .setId(BOUNTY_MANUAL_KEY)
                    .stacksTo(1)));
    public static final Item BOUNTY_EDITOR = Registry.register(
            BuiltInRegistries.ITEM,
            BOUNTY_EDITOR_ID,
            new BountyEditorItem(new Item.Properties()
                    .setId(BOUNTY_EDITOR_KEY)
                    .stacksTo(1)));

    private DailyBountyItems() {
    }

    public static void register() {
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.TOOLS_AND_UTILITIES)
                .register(entries -> entries.accept(BOUNTY_MANUAL));
    }

    public static boolean playerHasManual(ServerPlayer player) {
        return player.getInventory().contains(
                stack -> stack.is(BOUNTY_MANUAL));
    }

    public static void giveManual(ServerPlayer player) {
        player.getInventory().placeItemBackInInventory(new ItemStack(BOUNTY_MANUAL));
    }

    public static void giveEditor(ServerPlayer player) {
        player.getInventory().placeItemBackInInventory(new ItemStack(BOUNTY_EDITOR));
    }
}
