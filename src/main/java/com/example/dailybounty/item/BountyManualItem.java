package com.example.dailybounty.item;

import com.example.dailybounty.gui.BountyGuiService;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;

import java.util.List;

/**
 * Non-consumable entry item for the existing bounty menu.
 */
public final class BountyManualItem extends Item {
    public BountyManualItem(Settings settings) {
        super(settings);
    }

    @Override
    public TypedActionResult<ItemStack> use(
            World world, PlayerEntity user, Hand hand) {
        if (!world.isClient && user instanceof ServerPlayerEntity player) {
            BountyGuiService.open(player);
        }
        return TypedActionResult.success(user.getStackInHand(hand));
    }

    @Override
    public void appendTooltip(
            ItemStack stack,
            TooltipContext context,
            List<Text> tooltip,
            TooltipType type) {
        tooltip.add(Text.translatable(
                "item.daily_bounty.bounty_manual.tooltip.1")
                .formatted(Formatting.GOLD));
        tooltip.add(Text.translatable(
                "item.daily_bounty.bounty_manual.tooltip.2")
                .formatted(Formatting.DARK_AQUA));
        tooltip.add(Text.translatable(
                "item.daily_bounty.bounty_manual.tooltip.3")
                .formatted(Formatting.GRAY));
        tooltip.add(Text.translatable(
                "item.daily_bounty.bounty_manual.tooltip.4")
                .formatted(Formatting.GRAY));
        tooltip.add(Text.translatable(
                "item.daily_bounty.bounty_manual.tooltip.5")
                .formatted(Formatting.GREEN));
    }
}
