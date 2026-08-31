package com.example.dailybounty.gametest;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;

import com.example.dailybounty.DailyBountyMod;
import com.example.dailybounty.network.BountyEditorNetworking;
import com.example.dailybounty.network.BountyGuiNetworking;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.Element;
import net.minecraft.client.gui.screen.AccessibilityOnboardingScreen;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.screen.world.CreateWorldScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.util.ScreenshotRecorder;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class DailyBountyClientSmokeTest implements ClientModInitializer {
    private static final Logger LOGGER = LoggerFactory.getLogger(
            DailyBountyClientSmokeTest.class);
    private static final String TEST_MOD_ID = "daily_bounty_gametest";
    private static final String SCREENSHOT_NAME = "0000_daily-bounty-client-smoke.png";
    private static final int TIMEOUT_TICKS = 20 * 60 * 10;
    private static final int REQUIRED_READY_TICKS = 5;

    private Stage stage = Stage.WAIT_FOR_TITLE;
    private int elapsedTicks;
    private int readyTicks;

    @Override
    public void onInitializeClient() {
        LOGGER.info("Daily Bounty 1.21.1 client smoke test initialized.");
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
    }

    private void tick(MinecraftClient client) {
        if (stage == Stage.DONE) {
            return;
        }
        if (++elapsedTicks > TIMEOUT_TICKS) {
            String screen = client.currentScreen == null
                    ? "none"
                    : client.currentScreen.getClass().getName();
            throw new AssertionError(
                    "Client smoke test timed out in stage " + stage + " (screen: " + screen + ")");
        }

        switch (stage) {
            case WAIT_FOR_TITLE -> waitForTitle(client);
            case WAIT_FOR_CREATE_SCREEN -> waitForCreateScreen(client);
            case WAIT_FOR_WORLD -> waitForWorld(client);
            case WAIT_FOR_RENDER -> waitForRender(client);
            case WAIT_FOR_RETURN_TO_TITLE -> waitForReturnToTitle(client);
            case DONE -> {
            }
        }
    }

    private void waitForTitle(MinecraftClient client) {
        if (!(client.currentScreen instanceof TitleScreen)
                && !(client.currentScreen instanceof AccessibilityOnboardingScreen)) {
            return;
        }

        assertModInitialization();
        LOGGER.info("Opening the singleplayer world creation screen from {}.",
                client.currentScreen.getClass().getSimpleName());
        CreateWorldScreen.create(client, new TitleScreen());
        stage = Stage.WAIT_FOR_CREATE_SCREEN;
    }

    private void waitForCreateScreen(MinecraftClient client) {
        if (!(client.currentScreen instanceof CreateWorldScreen createWorldScreen)) {
            return;
        }

        createWorldScreen.getWorldCreator().setWorldName("Daily Bounty Client Smoke Test");
        Text createText = Text.translatable("selectWorld.create");

        for (Element child : createWorldScreen.children()) {
            if (child instanceof ButtonWidget button
                    && button.active
                    && button.getMessage().equals(createText)) {
                LOGGER.info("Creating the singleplayer smoke test world.");
                button.onPress();
                stage = Stage.WAIT_FOR_WORLD;
                return;
            }
        }
    }

    private void waitForWorld(MinecraftClient client) {
        if (client.world == null || client.player == null || client.getServer() == null) {
            return;
        }

        LOGGER.info("Client world, player, and integrated server are ready.");
        stage = Stage.WAIT_FOR_RENDER;
    }

    private void waitForRender(MinecraftClient client) {
        if (client.world == null || client.player == null || client.getServer() == null) {
            readyTicks = 0;
            return;
        }

        boolean renderReady = client.world.getChunkManager().getLoadedChunkCount() > 0
                && client.worldRenderer.getCompletedChunkCount() > 0
                && client.worldRenderer.isTerrainRenderComplete();
        if (!renderReady) {
            readyTicks = 0;
            return;
        }
        if (++readyTicks < REQUIRED_READY_TICKS) {
            return;
        }

        Path screenshot = takeScreenshot(client);
        LOGGER.info("Client smoke screenshot created at {} ({} bytes).",
                screenshot, fileSize(screenshot));
        LOGGER.info("Stopping the integrated server before disconnecting the 1.21.1 client.");
        client.getServer().stop(true);
        client.disconnect(new TitleScreen());
        stage = Stage.WAIT_FOR_RETURN_TO_TITLE;
    }

    private void waitForReturnToTitle(MinecraftClient client) {
        if (client.world != null || client.player != null || client.getServer() != null
                || !(client.currentScreen instanceof TitleScreen)) {
            return;
        }

        LOGGER.info("Returned to the title screen; stopping the client cleanly.");
        stage = Stage.DONE;
        client.scheduleStop();
    }

    private static void assertModInitialization() {
        FabricLoader loader = FabricLoader.getInstance();
        if (!loader.isModLoaded(DailyBountyMod.MOD_ID)) {
            throw new AssertionError("Daily Bounty was not loaded by Fabric Loader");
        }
        if (!loader.isModLoaded(TEST_MOD_ID)) {
            throw new AssertionError("Daily Bounty smoke test mod was not loaded");
        }
        if (DailyBountyMod.getConfig() == null) {
            throw new AssertionError("Daily Bounty common entrypoint did not initialize its config");
        }

        Set<Identifier> receivers = Set.copyOf(ClientPlayNetworking.getGlobalReceivers());
        assertReceiverRegistered(receivers, BountyGuiNetworking.OpenGuiPayload.ID.id());
        assertReceiverRegistered(receivers, BountyEditorNetworking.EditorDataPayload.ID.id());
    }

    private static void assertReceiverRegistered(
            Set<Identifier> receivers, Identifier expected) {
        if (!receivers.contains(expected)) {
            throw new AssertionError(
                    "Daily Bounty client entrypoint did not register receiver " + expected);
        }
    }

    private static Path takeScreenshot(MinecraftClient client) {
        Path screenshots = client.runDirectory.toPath().resolve("screenshots");
        Path screenshot = screenshots.resolve(SCREENSHOT_NAME);

        try {
            Files.createDirectories(screenshots);
            try (NativeImage image = ScreenshotRecorder.takeScreenshot(client.getFramebuffer())) {
                image.writeTo(screenshot);
            }
        } catch (IOException exception) {
            throw new AssertionError("Could not create client smoke screenshot", exception);
        }

        if (!Files.isRegularFile(screenshot) || fileSize(screenshot) == 0) {
            throw new AssertionError("Client smoke screenshot is missing or empty: " + screenshot);
        }
        return screenshot;
    }

    private static long fileSize(Path path) {
        try {
            return Files.size(path);
        } catch (IOException exception) {
            throw new AssertionError("Could not inspect file size: " + path, exception);
        }
    }

    private enum Stage {
        WAIT_FOR_TITLE,
        WAIT_FOR_CREATE_SCREEN,
        WAIT_FOR_WORLD,
        WAIT_FOR_RENDER,
        WAIT_FOR_RETURN_TO_TITLE,
        DONE
    }
}
