package com.example.dailybounty.gui;

import com.example.dailybounty.network.BountyGuiNetworking;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.screen.SimpleNamedScreenHandlerFactory;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

/**
 * Opens the bounty GUI. The custom client Screen is the primary path; the old
 * server-driven vanilla 9x6 menu remains available as a safe fallback.
 */
public final class BountyGuiService {
    private BountyGuiService() {
    }

    public static void open(ServerPlayerEntity player) {
        if (sendCustomSnapshot(player)) {
            return;
        }
        openLegacy(player);
    }

    public static boolean sendCustomSnapshot(ServerPlayerEntity player) {
        if (!ServerPlayNetworking.canSend(
                player, BountyGuiNetworking.OpenGuiPayload.ID)) {
            return false;
        }
        ServerPlayNetworking.send(
                player,
                new BountyGuiNetworking.OpenGuiPayload(
                        BountyGuiSnapshotBuilder.build(player)));
        return true;
    }

    public static void openLegacy(ServerPlayerEntity player) {
        player.openHandledScreen(new SimpleNamedScreenHandlerFactory(
                (syncId, playerInventory, ignored) ->
                        new BountyMenuScreenHandler(
                                syncId, playerInventory, player),
                Text.literal("每日悬赏")));
    }
}
