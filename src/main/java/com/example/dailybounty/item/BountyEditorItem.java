package com.example.dailybounty.item;

import com.example.dailybounty.network.BountyEditorNetworking;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

/**
 * Admin-only entry item for the in-game task config editor.
 */
public final class BountyEditorItem extends Item {
    public BountyEditorItem(Properties settings) {
        super(settings);
    }

    @Override
    public void inventoryTick(
            ItemStack stack,
            ServerLevel world,
            Entity entity,
            EquipmentSlot slot) {
        super.inventoryTick(stack, world, entity, slot);
        if (stack.isEmpty() || !(entity instanceof ServerPlayer player)) {
            return;
        }
        if (canHoldEditor(player)) {
            return;
        }
        stack.setCount(0);
        player.displayClientMessage(Component.literal("悬赏编辑器只能由创造模式管理员持有。")
                .withStyle(ChatFormatting.RED), false);
    }

    @Override
    public InteractionResult use(
            Level world, Player user, InteractionHand hand) {
        if (!world.isClientSide() && user instanceof ServerPlayer player) {
            BountyEditorNetworking.open(player);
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
        textConsumer.accept(Component.literal("整合包作者/管理员配置工具")
                .withStyle(ChatFormatting.GOLD));
        textConsumer.accept(Component.literal("仅创造模式 + OP 2 可打开")
                .withStyle(ChatFormatting.RED));
        textConsumer.accept(Component.literal("不参与普通玩家悬赏流程")
                .withStyle(ChatFormatting.GRAY));
    }

    private static boolean canHoldEditor(ServerPlayer player) {
        return player.isCreative()
                && player.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER);
    }
}
