package com.example.dailybounty.util;

import net.minecraft.text.ClickEvent;
import net.minecraft.text.HoverEvent;
import net.minecraft.text.MutableText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

/**
 * Centralizes the first version's hard-coded messages so later translation is
 * a small, isolated change.
 */
public final class TextUtil {
    private TextUtil() {
    }

    public static MutableText prefix() {
        return Text.literal("[每日悬赏] ").formatted(Formatting.GOLD);
    }

    public static Text info(String message) {
        return prefix().append(Text.literal(message).formatted(Formatting.YELLOW));
    }

    public static Text success(String message) {
        return prefix().append(Text.literal(message).formatted(Formatting.GREEN));
    }

    public static Text error(String message) {
        return prefix().append(Text.literal(message).formatted(Formatting.RED));
    }

    public static Text taskCompleted(String title, String taskId) {
        String command = "/bounty claim " + taskId;
        MutableText button = Text.literal("[领取奖励]").styled(style -> style
                .withColor(Formatting.GREEN)
                .withUnderline(true)
                .withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, command))
                .withHoverEvent(new HoverEvent(
                        HoverEvent.Action.SHOW_TEXT,
                        Text.literal("点击领取该任务奖励\n" + command)))
                .withInsertion(command));
        return prefix()
                .append(Text.literal("任务完成：" + title
                        + "，手动命令：" + command + " ")
                        .formatted(Formatting.GREEN))
                .append(button);
    }

    public static Text claimableReminder(int count) {
        String command = "/bounty claimall";
        MutableText button = Text.literal("[领取全部]").styled(style -> style
                .withColor(Formatting.GREEN)
                .withUnderline(true)
                .withClickEvent(new ClickEvent(
                        ClickEvent.Action.RUN_COMMAND, command))
                .withHoverEvent(new HoverEvent(
                        HoverEvent.Action.SHOW_TEXT,
                        Text.literal("领取所有已完成悬赏奖励\n" + command)))
                .withInsertion(command));
        return prefix()
                .append(Text.literal("你有 " + count + " 个悬赏奖励可领取。")
                        .formatted(Formatting.YELLOW))
                .append(Text.literal(" "))
                .append(button)
                .append(Text.literal(" 或输入 " + command + "。")
                        .formatted(Formatting.GRAY));
    }

    public static MutableText taskLine(String period, String title, String id,
                                       int progress, int amount, boolean claimed) {
        Formatting stateColor = claimed ? Formatting.GRAY
                : progress >= amount ? Formatting.GREEN : Formatting.WHITE;
        String state = claimed ? "已领取" : progress >= amount ? "可领取" : "进行中";
        MutableText line = Text.literal("  [" + period + "] ").formatted(Formatting.AQUA)
                .append(Text.literal(title).formatted(stateColor))
                .append(Text.literal(" (" + id + ") - "
                        + progress + "/" + amount + " - " + state)
                        .formatted(Formatting.GRAY));
        if (!claimed && progress >= amount) {
            line.append(Text.literal("，输入 /bounty claim " + id)
                    .formatted(Formatting.GOLD));
        }
        return line;
    }
}
