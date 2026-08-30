package com.example.dailybounty.item;

import com.example.dailybounty.network.BountyEditorNetworking;
import net.minecraft.command.DefaultPermissions;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.component.type.TooltipDisplayComponent;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.tooltip.TooltipType;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Formatting;
import net.minecraft.util.Hand;
import net.minecraft.world.World;

import java.util.function.Consumer;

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
            ServerWorld world,
            Entity entity,
            EquipmentSlot slot) {
        super.inventoryTick(stack, world, entity, slot);
        if (stack.isEmpty() || !(entity instanceof ServerPlayerEntity player)) {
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
    public ActionResult use(
            World world, PlayerEntity user, Hand hand) {
        if (!world.isClient() && user instanceof ServerPlayerEntity player) {
            BountyEditorNetworking.open(player);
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
        textConsumer.accept(Text.literal("整合包作者/管理员配置工具")
                .formatted(Formatting.GOLD));
        textConsumer.accept(Text.literal("仅创造模式 + OP 2 可打开")
                .formatted(Formatting.RED));
        textConsumer.accept(Text.literal("不参与普通玩家悬赏流程")
                .formatted(Formatting.GRAY));
    }

    private static boolean canHoldEditor(ServerPlayerEntity player) {
        return player.isCreative()
                && player.getPermissions().hasPermission(DefaultPermissions.GAMEMASTERS);
    }
}
