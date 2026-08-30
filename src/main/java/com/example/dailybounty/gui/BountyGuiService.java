package com.example.dailybounty.gui;

import com.example.dailybounty.network.BountyGuiNetworking;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;

/**
 * Opens the bounty GUI. The custom client Screen is the primary path; the old
 * server-driven vanilla 9x6 menu remains available as a safe fallback.
 */
public final class BountyGuiService {
    private BountyGuiService() {
    }

    public static void open(ServerPlayer player) {
        if (sendCustomSnapshot(player)) {
            return;
        }
        openLegacy(player);
    }

    public static boolean sendCustomSnapshot(ServerPlayer player) {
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

    public static void openLegacy(ServerPlayer player) {
        player.openMenu(new SimpleMenuProvider(
                (syncId, playerInventory, ignored) ->
                        new BountyMenuScreenHandler(
                                syncId, playerInventory, player),
                Component.literal("每日悬赏")));
    }
}
