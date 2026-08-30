package com.example.dailybounty.util;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;

/**
 * Centralizes the first version's hard-coded messages so later translation is
 * a small, isolated change.
 */
public final class TextUtil {
    private TextUtil() {
    }

    public static MutableComponent prefix() {
        return Component.literal("[每日悬赏] ").withStyle(ChatFormatting.GOLD);
    }

    public static Component info(String message) {
        return prefix().append(Component.literal(message).withStyle(ChatFormatting.YELLOW));
    }

    public static Component success(String message) {
        return prefix().append(Component.literal(message).withStyle(ChatFormatting.GREEN));
    }

    public static Component error(String message) {
        return prefix().append(Component.literal(message).withStyle(ChatFormatting.RED));
    }

    public static Component taskCompleted(String title, String taskId) {
        String command = "/bounty claim " + taskId;
        MutableComponent button = Component.literal("[领取奖励]").withStyle(style -> style
                .withColor(ChatFormatting.GREEN)
                .withUnderlined(true)
                .withClickEvent(new ClickEvent.RunCommand(command))
                .withHoverEvent(new HoverEvent.ShowText(
                        Component.literal("点击领取该任务奖励\n" + command)))
                .withInsertion(command));
        return prefix()
                .append(Component.literal("任务完成：" + title
                        + "，手动命令：" + command + " ")
                        .withStyle(ChatFormatting.GREEN))
                .append(button);
    }

    public static Component claimableReminder(int count) {
        String command = "/bounty claimall";
        MutableComponent button = Component.literal("[领取全部]").withStyle(style -> style
                .withColor(ChatFormatting.GREEN)
                .withUnderlined(true)
                .withClickEvent(new ClickEvent.RunCommand(command))
                .withHoverEvent(new HoverEvent.ShowText(
                        Component.literal("领取所有已完成悬赏奖励\n" + command)))
                .withInsertion(command));
        return prefix()
                .append(Component.literal("你有 " + count + " 个悬赏奖励可领取。")
                        .withStyle(ChatFormatting.YELLOW))
                .append(Component.literal(" "))
                .append(button)
                .append(Component.literal(" 或输入 " + command + "。")
                        .withStyle(ChatFormatting.GRAY));
    }

    public static MutableComponent taskLine(String period, String title, String id,
                                       int progress, int amount, boolean claimed) {
        ChatFormatting stateColor = claimed ? ChatFormatting.GRAY
                : progress >= amount ? ChatFormatting.GREEN : ChatFormatting.WHITE;
        String state = claimed ? "已领取" : progress >= amount ? "可领取" : "进行中";
        MutableComponent line = Component.literal("  [" + period + "] ").withStyle(ChatFormatting.AQUA)
                .append(Component.literal(title).withStyle(stateColor))
                .append(Component.literal(" (" + id + ") - "
                        + progress + "/" + amount + " - " + state)
                        .withStyle(ChatFormatting.GRAY));
        if (!claimed && progress >= amount) {
            line.append(Component.literal("，输入 /bounty claim " + id)
                    .withStyle(ChatFormatting.GOLD));
        }
        return line;
    }
}
