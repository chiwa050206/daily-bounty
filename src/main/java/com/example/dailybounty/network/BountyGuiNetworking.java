package com.example.dailybounty.network;

import com.example.dailybounty.DailyBountyMod;
import com.example.dailybounty.gui.BountyGuiService;
import com.example.dailybounty.gui.BountyGuiSnapshot;
import com.example.dailybounty.task.TaskService;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;

/**
 * Custom GUI networking. The server stays authoritative; client packets only
 * request existing actions and then receive a fresh snapshot.
 */
public final class BountyGuiNetworking {
    private BountyGuiNetworking() {
    }

    public static void registerCommon() {
        PayloadTypeRegistry.clientboundPlay().register(
                OpenGuiPayload.ID, OpenGuiPayload.CODEC);
        PayloadTypeRegistry.serverboundPlay().register(
                GuiActionPayload.ID, GuiActionPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(
                GuiActionPayload.ID,
                (payload, context) -> handleAction(context.player(), payload));
    }

    private static void handleAction(
            ServerPlayer player, GuiActionPayload payload) {
        try {
            switch (payload.action()) {
                case "claim" -> {
                    if (!payload.taskId().isBlank()) {
                        TaskService.claim(player, payload.taskId());
                    }
                }
                case "claim_all" -> TaskService.claimAll(player);
                case "submit" -> {
                    if (!payload.taskId().isBlank()) {
                        TaskService.submit(player, payload.taskId(), null);
                    }
                }
                case "notify_on" -> TaskService.setNotifyEnabled(player, true);
                case "notify_off" -> TaskService.setNotifyEnabled(player, false);
                case "refresh", "open" -> {
                    // Snapshot refresh only.
                }
                default -> DailyBountyMod.LOGGER.warn(
                        "Unknown bounty GUI action from {}: {}",
                        player.getGameProfile().name(), payload.action());
            }
        } catch (RuntimeException exception) {
            DailyBountyMod.LOGGER.error(
                    "Could not handle bounty GUI action {} for {}",
                    payload.action(), player.getGameProfile().name(), exception);
        }
        BountyGuiService.sendCustomSnapshot(player);
    }

    public record OpenGuiPayload(BountyGuiSnapshot snapshot)
            implements CustomPacketPayload {
        public static final CustomPacketPayload.Type<OpenGuiPayload> ID =
                new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(
                        DailyBountyMod.MOD_ID, "open_bounty_gui"));
        public static final StreamCodec<RegistryFriendlyByteBuf, OpenGuiPayload> CODEC =
                CustomPacketPayload.codec(
                        (payload, buf) -> payload.snapshot().write(buf),
                        buf -> new OpenGuiPayload(BountyGuiSnapshot.read(buf)));

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return ID;
        }
    }

    public record GuiActionPayload(String action, String taskId)
            implements CustomPacketPayload {
        private static final int MAX_ACTION_LENGTH = 32;
        private static final int MAX_TASK_ID_LENGTH = 128;
        public static final CustomPacketPayload.Type<GuiActionPayload> ID =
                new CustomPacketPayload.Type<>(Identifier.fromNamespaceAndPath(
                        DailyBountyMod.MOD_ID, "bounty_gui_action"));
        public static final StreamCodec<RegistryFriendlyByteBuf, GuiActionPayload> CODEC =
                CustomPacketPayload.codec(
                        (payload, buf) -> {
                            buf.writeUtf(
                                    safe(payload.action()), MAX_ACTION_LENGTH);
                            buf.writeUtf(
                                    safe(payload.taskId()), MAX_TASK_ID_LENGTH);
                        },
                        buf -> new GuiActionPayload(
                                buf.readUtf(MAX_ACTION_LENGTH),
                                buf.readUtf(MAX_TASK_ID_LENGTH)));

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return ID;
        }

        private static String safe(String value) {
            return value == null ? "" : value;
        }
    }
}
