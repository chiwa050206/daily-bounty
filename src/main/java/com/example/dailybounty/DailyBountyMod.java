package com.example.dailybounty;

import com.example.dailybounty.config.BountyConfig;
import com.example.dailybounty.command.BountyCommand;
import com.example.dailybounty.event.BiomeExploreTracker;
import com.example.dailybounty.event.BountyEventHandler;
import com.example.dailybounty.event.BountyNotificationTracker;
import com.example.dailybounty.event.FishingProgressTracker;
import com.example.dailybounty.event.InventoryProgressTracker;
import com.example.dailybounty.event.TradeProgressTracker;
import com.example.dailybounty.item.DailyBountyItems;
import com.example.dailybounty.network.BountyEditorNetworking;
import com.example.dailybounty.network.BountyGuiNetworking;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Daily Bounty's common entry point.
 */
public final class DailyBountyMod implements ModInitializer {
    public static final String MOD_ID = "daily_bounty";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
    private static BountyConfig config;

    @Override
    public void onInitialize() {
        DailyBountyItems.register();
        BountyGuiNetworking.registerCommon();
        BountyEditorNetworking.registerCommon();
        config = BountyConfig.load();
        BountyCommand.register();
        BountyEventHandler.registerKillEvents();
        BountyEventHandler.registerBlockEvents();
        InventoryProgressTracker.register();
        FishingProgressTracker.register();
        TradeProgressTracker.register();
        BiomeExploreTracker.register();
        BountyNotificationTracker.register();
        ServerLifecycleEvents.SERVER_STARTED.register(
                server -> config.bindRuntimeRegistries(server.getRegistryManager()));
        LOGGER.info("Daily Bounty initialized.");
    }

    public static BountyConfig getConfig() {
        return config;
    }

    public static void reloadConfig() {
        config = BountyConfig.load();
    }
}
