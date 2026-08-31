package com.example.dailybounty.gametest;

import com.example.dailybounty.DailyBountyMod;
import com.example.dailybounty.network.BountyEditorNetworking;
import com.example.dailybounty.network.BountyGuiNetworking;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.resources.Identifier;

@SuppressWarnings("UnstableApiUsage")
public final class DailyBountyClientSmokeTest implements FabricClientGameTest {
    private static final String TEST_MOD_ID = "daily_bounty_gametest";
    private static final String SCREENSHOT_NAME = "daily-bounty-client-smoke";

    @Override
    public void runTest(ClientGameTestContext context) {
        assertModInitialization(context);

        try (TestSingleplayerContext singleplayer = context.worldBuilder().create()) {
            context.waitFor(client -> client.level != null
                    && client.player != null
                    && client.getSingleplayerServer() != null);
            singleplayer.getConnection().waitForChunksRender();

            Path screenshot = context.takeScreenshot(SCREENSHOT_NAME);
            if (!Files.isRegularFile(screenshot)) {
                throw new AssertionError(
                        "Client smoke screenshot was not created: " + screenshot);
            }
            try {
                if (Files.size(screenshot) == 0) {
                    throw new AssertionError(
                            "Client smoke screenshot is empty: " + screenshot);
                }
            } catch (IOException exception) {
                throw new AssertionError(
                        "Could not inspect client smoke screenshot: " + screenshot,
                        exception);
            }
        }
    }

    private static void assertModInitialization(ClientGameTestContext context) {
        FabricLoader loader = FabricLoader.getInstance();
        if (!loader.isModLoaded(DailyBountyMod.MOD_ID)) {
            throw new AssertionError("Daily Bounty was not loaded by Fabric Loader");
        }
        if (!loader.isModLoaded(TEST_MOD_ID)) {
            throw new AssertionError("Daily Bounty GameTest mod was not loaded");
        }
        if (DailyBountyMod.getConfig() == null) {
            throw new AssertionError(
                    "Daily Bounty common entrypoint did not initialize its config");
        }

        Set<Identifier> clientReceivers = context.computeOnClient(
                client -> Set.copyOf(ClientPlayNetworking.getGlobalReceivers()));
        assertReceiverRegistered(
                clientReceivers, BountyGuiNetworking.OpenGuiPayload.ID.id());
        assertReceiverRegistered(
                clientReceivers, BountyEditorNetworking.EditorDataPayload.ID.id());
    }

    private static void assertReceiverRegistered(
            Set<Identifier> receivers, Identifier expected) {
        if (!receivers.contains(expected)) {
            throw new AssertionError(
                    "Daily Bounty client entrypoint did not register receiver " + expected);
        }
    }
}
