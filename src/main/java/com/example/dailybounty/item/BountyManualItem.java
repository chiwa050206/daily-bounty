package com.example.dailybounty.item;

import com.example.dailybounty.gui.BountyGuiService;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

/**
 * Non-consumable entry item for the existing bounty menu.
 */
public final class BountyManualItem extends Item {
    public BountyManualItem(Properties settings) {
        super(settings);
    }

    @Override
    public InteractionResult use(
            Level world, Player user, InteractionHand hand) {
        if (!world.isClientSide() && user instanceof ServerPlayer player) {
            BountyGuiService.open(player);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public void appendHoverText(
            ItemStack stack,
            TooltipContext context,
            TooltipDisplay displayComponent,
            Consumer<Component> textConsumer,
            TooltipFlag type) {
        textConsumer.accept(Component.translatable(
                "item.daily_bounty.bounty_manual.tooltip.1")
                .withStyle(ChatFormatting.GOLD));
        textConsumer.accept(Component.translatable(
                "item.daily_bounty.bounty_manual.tooltip.2")
                .withStyle(ChatFormatting.DARK_AQUA));
        textConsumer.accept(Component.translatable(
                "item.daily_bounty.bounty_manual.tooltip.3")
                .withStyle(ChatFormatting.GRAY));
        textConsumer.accept(Component.translatable(
                "item.daily_bounty.bounty_manual.tooltip.4")
                .withStyle(ChatFormatting.GRAY));
        textConsumer.accept(Component.translatable(
                "item.daily_bounty.bounty_manual.tooltip.5")
                .withStyle(ChatFormatting.GREEN));
    }
}
