package com.example.dailybounty.data;

import com.mojang.serialization.Codec;
import com.example.dailybounty.DailyBountyMod;
import com.example.dailybounty.config.BountyConfig;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.clock.WorldClocks;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.level.saveddata.SavedDataType;
import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * World-level persistent storage. Minecraft 26.2 stores this at
 * world/dimensions/minecraft/overworld/data/daily_bounty/daily_bounty.dat.
 * Older flat saves are copied into that namespaced location before loading, so
 * no external database is required.
 */
public final class BountyStateManager extends SavedData {
    private static final Identifier SAVE_ID = Identifier.fromNamespaceAndPath(
            DailyBountyMod.MOD_ID, DailyBountyMod.MOD_ID);
    private static final Codec<BountyStateManager> CODEC = CompoundTag.CODEC.xmap(
            BountyStateManager::fromNbt,
            BountyStateManager::toNbt
    );
    private static final SavedDataType<BountyStateManager> TYPE =
            new SavedDataType<>(
            SAVE_ID,
            BountyStateManager::new,
            CODEC,
            null
    );

    private final Map<UUID, PlayerBountyData> players = new HashMap<>();
    private long selectionSalt = ThreadLocalRandom.current().nextLong();

    public static BountyStateManager get(MinecraftServer server) {
        migrateLegacySaveIfNeeded(server);
        return server.overworld().getDataStorage().computeIfAbsent(TYPE);
    }

    private static void migrateLegacySaveIfNeeded(MinecraftServer server) {
        Path worldDirectory = server.getWorldPath(LevelResource.ROOT);
        Path overworldDataDirectory = DimensionType.getStorageFolder(
                Level.OVERWORLD, worldDirectory).resolve("data");
        Path currentPath = SAVE_ID.withSuffix(".dat")
                .resolveAgainst(overworldDataDirectory);
        Path legacyPath = server.getWorldPath(LevelResource.DATA)
                .resolve(DailyBountyMod.MOD_ID + ".dat");
        if (Files.exists(currentPath) || !Files.exists(legacyPath)) {
            return;
        }
        if (!Files.isRegularFile(legacyPath)) {
            throw new IllegalStateException(
                    "Legacy Daily Bounty save is not a regular file: " + legacyPath);
        }

        Path temporaryPath = currentPath.resolveSibling(
                currentPath.getFileName() + ".migrating");
        try {
            CompoundTag root = NbtIo.readCompressed(
                    legacyPath, NbtAccounter.unlimitedHeap());
            fromNbt(root.getCompound("data").orElseThrow());
            Files.createDirectories(currentPath.getParent());
            Files.copy(legacyPath, temporaryPath, StandardCopyOption.REPLACE_EXISTING);
            try {
                Files.move(temporaryPath, currentPath, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException exception) {
                Files.move(temporaryPath, currentPath);
            }
            DailyBountyMod.LOGGER.info(
                    "Copied legacy Daily Bounty save from {} to {}",
                    legacyPath, currentPath);
        } catch (IOException | RuntimeException exception) {
            try {
                Files.deleteIfExists(temporaryPath);
            } catch (IOException cleanupException) {
                exception.addSuppressed(cleanupException);
            }
            throw new IllegalStateException(
                    "Could not migrate legacy Daily Bounty save " + legacyPath,
                    exception);
        }
    }

    public PlayerBountyData getOrCreatePlayer(ServerPlayer player, BountyConfig config) {
        PlayerBountyData data = players.computeIfAbsent(player.getUUID(), PlayerBountyData::new);
        boolean changed = data.updateLastKnownPlayerName(
                player.getGameProfile().name());
        changed |= data.refreshAndReconcile(
                config, currentOverworldTime(player.level().getServer()),
                selectionSalt);
        if (changed) {
            setDirty();
        }
        return data;
    }

    public PlayerBountyData getPlayer(UUID playerId) {
        return players.get(playerId);
    }

    public int getPlayerCount() {
        return players.size();
    }

    public List<PlayerBountyData> getPlayers() {
        return List.copyOf(players.values());
    }

    public int refreshAndReconcileAllPlayers(
            MinecraftServer server, BountyConfig config) {
        int changedCount = 0;
        long timeOfDay = currentOverworldTime(server);
        for (PlayerBountyData data : players.values()) {
            if (data.refreshAndReconcile(config, timeOfDay, selectionSalt)) {
                changedCount++;
            }
        }
        if (changedCount > 0) {
            setDirty();
        }
        return changedCount;
    }

    public void resetPlayer(
            MinecraftServer server, UUID playerId, BountyConfig config) {
        PlayerBountyData data = players.computeIfAbsent(playerId, PlayerBountyData::new);
        data.reset(config, currentOverworldTime(server), selectionSalt);
        setDirty();
    }

    public void rerollPlayer(
            ServerPlayer player,
            BountyConfig config,
            boolean rerollDaily,
            boolean rerollWeekly) {
        PlayerBountyData data = getOrCreatePlayer(player, config);
        data.reroll(config, selectionSalt, rerollDaily, rerollWeekly);
        setDirty();
    }

    /**
     * Used after reward claims where immediate persistence matters.
     */
    public void saveNow(MinecraftServer server) {
        setDirty();
        server.overworld().getDataStorage().saveAndJoin();
    }

    public static long currentOverworldTime(MinecraftServer server) {
        var overworldClock = server.registryAccess()
                .lookupOrThrow(Registries.WORLD_CLOCK)
                .getOrThrow(WorldClocks.OVERWORLD);
        return server.clockManager().getTotalTicks(overworldClock);
    }

    private CompoundTag toNbt() {
        CompoundTag nbt = new CompoundTag();
        nbt.putLong("SelectionSalt", selectionSalt);
        ListTag playerList = new ListTag();
        players.values().stream()
                .sorted((left, right) -> left.getPlayerId().compareTo(right.getPlayerId()))
                .forEach(player -> playerList.add(player.toNbt()));
        nbt.put("Players", playerList);
        return nbt;
    }

    private static BountyStateManager fromNbt(CompoundTag nbt) {
        BountyStateManager state = new BountyStateManager();
        if (nbt.contains("SelectionSalt")) {
            state.selectionSalt = nbt.getLongOr("SelectionSalt", 0L);
        } else {
            // Old worlds receive a salt without invalidating any legacy progress.
            state.setDirty();
        }
        ListTag playerList = nbt.getListOrEmpty("Players");
        for (int index = 0; index < playerList.size(); index++) {
            try {
                PlayerBountyData player = PlayerBountyData.fromNbt(
                        playerList.getCompound(index).orElseThrow());
                state.players.put(player.getPlayerId(), player);
            } catch (RuntimeException exception) {
                DailyBountyMod.LOGGER.error("Skipped invalid saved bounty data at player index {}", index, exception);
            }
        }
        return state;
    }
}
