package com.example.dailybounty.client;

import com.example.dailybounty.client.gui.BountyPanelScreen;
import com.example.dailybounty.client.gui.BountyEditorScreen;
import com.example.dailybounty.network.BountyEditorNetworking;
import com.example.dailybounty.network.BountyGuiNetworking;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.MinecraftClient;

/**
 * Client entry point for the custom bounty panel.
 */
public final class DailyBountyClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ClientPlayNetworking.registerGlobalReceiver(
                BountyGuiNetworking.OpenGuiPayload.ID,
                (payload, context) -> {
                    MinecraftClient client = context.client();
                    if (client.currentScreen instanceof BountyPanelScreen screen) {
                        screen.updateSnapshot(payload.snapshot());
                    } else {
                        client.setScreen(new BountyPanelScreen(payload.snapshot()));
                    }
                });
        ClientPlayNetworking.registerGlobalReceiver(
                BountyEditorNetworking.EditorDataPayload.ID,
                (payload, context) -> {
                    MinecraftClient client = context.client();
                    if (client.currentScreen instanceof BountyEditorScreen screen) {
                        screen.updateData(payload.snapshot(), payload.message());
                    } else {
                        client.setScreen(new BountyEditorScreen(
                                payload.snapshot(), payload.message()));
                    }
                });
    }
}
