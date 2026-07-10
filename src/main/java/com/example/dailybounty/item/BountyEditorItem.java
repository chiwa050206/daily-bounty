package com.example.dailybounty.item;

import com.example.dailybounty.network.BountyEditorNetworking;
import net.minecraft.entity.Entity;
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
 * Admin-only entry item for the in-game task config editor.
 */
public final class BountyEditorItem extends Item {
    public BountyEditorItem(Settings settings) {
        super(settings);
    }

    @Override
    public void inventoryTick(
            ItemStack stack,
            World world,
            Entity entity,
            int slot,
            boolean selected) {
        super.inventoryTick(stack, world, entity, slot, selected);
        if (world.isClient || stack.isEmpty()
                || !(entity instanceof ServerPlayerEntity player)) {
            return;
        }
        if (canHoldEditor(player)) {
            return;
        }
        stack.setCount(0);
        player.sendMessage(Text.literal("悬赏编辑器只能由创造模式管理员持有。")
                .formatted(Formatting.RED), false);
    }

    @Override
    public TypedActionResult<ItemStack> use(
            World world, PlayerEntity user, Hand hand) {
        if (!world.isClient && user instanceof ServerPlayerEntity player) {
            BountyEditorNetworking.open(player);
        }
        return TypedActionResult.success(user.getStackInHand(hand));
    }

    @Override
    public void appendTooltip(
            ItemStack stack,
            TooltipContext context,
            List<Text> tooltip,
            TooltipType type) {
        tooltip.add(Text.literal("整合包作者/管理员配置工具")
                .formatted(Formatting.GOLD));
        tooltip.add(Text.literal("仅创造模式 + OP 2 可打开")
                .formatted(Formatting.RED));
        tooltip.add(Text.literal("不参与普通玩家悬赏流程")
                .formatted(Formatting.GRAY));
    }

    private static boolean canHoldEditor(ServerPlayerEntity player) {
        return player.isCreative() && player.hasPermissionLevel(2);
    }
}
