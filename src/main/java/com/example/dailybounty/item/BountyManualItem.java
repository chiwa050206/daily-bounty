package com.example.dailybounty.item;

import com.example.dailybounty.gui.BountyGuiService;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.component.type.TooltipDisplayComponent;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.world.World;

import java.util.function.Consumer;

/**
 * Non-consumable entry item for the existing bounty menu.
 */
public final class BountyManualItem extends Item {
    public BountyManualItem(Settings settings) {
        super(settings);
    }

    @Override
    public ActionResult use(
            World world, PlayerEntity user, Hand hand) {
        if (!world.isClient() && user instanceof ServerPlayerEntity player) {
            BountyGuiService.open(player);
        }
        return ActionResult.SUCCESS;
    }

    @Override
    public void appendTooltip(
            ItemStack stack,
            TooltipContext context,
            TooltipDisplayComponent displayComponent,
            Consumer<Text> textConsumer,
            TooltipType type) {
        textConsumer.accept(Text.translatable(
                "item.daily_bounty.bounty_manual.tooltip.1")
                .formatted(Formatting.GOLD));
        textConsumer.accept(Text.translatable(
                "item.daily_bounty.bounty_manual.tooltip.2")
                .formatted(Formatting.DARK_AQUA));
        textConsumer.accept(Text.translatable(
                "item.daily_bounty.bounty_manual.tooltip.3")
                .formatted(Formatting.GRAY));
        textConsumer.accept(Text.translatable(
                "item.daily_bounty.bounty_manual.tooltip.4")
                .formatted(Formatting.GRAY));
        textConsumer.accept(Text.translatable(
                "item.daily_bounty.bounty_manual.tooltip.5")
                .formatted(Formatting.GREEN));
    }
}
