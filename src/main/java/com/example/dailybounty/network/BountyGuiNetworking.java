package com.example.dailybounty.network;

import com.example.dailybounty.DailyBountyMod;
import com.example.dailybounty.gui.BountyGuiService;
import com.example.dailybounty.gui.BountyGuiSnapshot;
import com.example.dailybounty.task.TaskService;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;

/**
 * Custom GUI networking. The server stays authoritative; client packets only
 * request existing actions and then receive a fresh snapshot.
 */
public final class BountyGuiNetworking {
    private BountyGuiNetworking() {
    }

    public static void registerCommon() {
        PayloadTypeRegistry.playS2C().register(
                OpenGuiPayload.ID, OpenGuiPayload.CODEC);
        PayloadTypeRegistry.playC2S().register(
                GuiActionPayload.ID, GuiActionPayload.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(
                GuiActionPayload.ID,
                (payload, context) -> handleAction(context.player(), payload));
    }

    private static void handleAction(
            ServerPlayerEntity player, GuiActionPayload payload) {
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
                        player.getGameProfile().getName(), payload.action());
            }
        } catch (RuntimeException exception) {
            DailyBountyMod.LOGGER.error(
                    "Could not handle bounty GUI action {} for {}",
                    payload.action(), player.getGameProfile().getName(), exception);
        }
        BountyGuiService.sendCustomSnapshot(player);
    }

    public record OpenGuiPayload(BountyGuiSnapshot snapshot)
            implements CustomPayload {
        public static final CustomPayload.Id<OpenGuiPayload> ID =
                new CustomPayload.Id<>(Identifier.of(
                        DailyBountyMod.MOD_ID, "open_bounty_gui"));
        public static final PacketCodec<RegistryByteBuf, OpenGuiPayload> CODEC =
                CustomPayload.codecOf(
                        (payload, buf) -> payload.snapshot().write(buf),
                        buf -> new OpenGuiPayload(BountyGuiSnapshot.read(buf)));

        @Override
        public Id<? extends CustomPayload> getId() {
            return ID;
        }
    }

    public record GuiActionPayload(String action, String taskId)
            implements CustomPayload {
        private static final int MAX_ACTION_LENGTH = 32;
        private static final int MAX_TASK_ID_LENGTH = 128;
        public static final CustomPayload.Id<GuiActionPayload> ID =
                new CustomPayload.Id<>(Identifier.of(
                        DailyBountyMod.MOD_ID, "bounty_gui_action"));
        public static final PacketCodec<RegistryByteBuf, GuiActionPayload> CODEC =
                CustomPayload.codecOf(
                        (payload, buf) -> {
                            buf.writeString(
                                    safe(payload.action()), MAX_ACTION_LENGTH);
                            buf.writeString(
                                    safe(payload.taskId()), MAX_TASK_ID_LENGTH);
                        },
                        buf -> new GuiActionPayload(
                                buf.readString(MAX_ACTION_LENGTH),
                                buf.readString(MAX_TASK_ID_LENGTH)));

        @Override
        public Id<? extends CustomPayload> getId() {
            return ID;
        }

        private static String safe(String value) {
            return value == null ? "" : value;
        }
    }
}
