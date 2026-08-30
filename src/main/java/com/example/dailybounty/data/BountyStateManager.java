package com.example.dailybounty.data;

import com.mojang.serialization.Codec;
import com.example.dailybounty.DailyBountyMod;
import com.example.dailybounty.config.BountyConfig;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtList;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.world.PersistentState;
import net.minecraft.world.PersistentStateType;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * World-level persistent storage. Minecraft writes this state to
 * world/data/daily_bounty.dat, so no external database is required.
 */
public final class BountyStateManager extends PersistentState {
    private static final String SAVE_ID = DailyBountyMod.MOD_ID;
    private static final Codec<BountyStateManager> CODEC = NbtCompound.CODEC.xmap(
            BountyStateManager::fromNbt,
            BountyStateManager::toNbt
    );
    private static final PersistentStateType<BountyStateManager> TYPE =
            new PersistentStateType<>(
            SAVE_ID,
            BountyStateManager::new,
            CODEC,
            null
    );

    private final Map<UUID, PlayerBountyData> players = new HashMap<>();
    private long selectionSalt = ThreadLocalRandom.current().nextLong();

    public static BountyStateManager get(MinecraftServer server) {
        return server.getOverworld().getPersistentStateManager().getOrCreate(TYPE);
    }

    public PlayerBountyData getOrCreatePlayer(ServerPlayerEntity player, BountyConfig config) {
        PlayerBountyData data = players.computeIfAbsent(player.getUuid(), PlayerBountyData::new);
        boolean changed = data.updateLastKnownPlayerName(
                player.getGameProfile().name());
        changed |= data.refreshAndReconcile(
                config, player.getEntityWorld().getServer().getOverworld().getTimeOfDay(),
                selectionSalt);
        if (changed) {
            markDirty();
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
        long timeOfDay = server.getOverworld().getTimeOfDay();
        for (PlayerBountyData data : players.values()) {
            if (data.refreshAndReconcile(config, timeOfDay, selectionSalt)) {
                changedCount++;
            }
        }
        if (changedCount > 0) {
            markDirty();
        }
        return changedCount;
    }

    public void resetPlayer(
            MinecraftServer server, UUID playerId, BountyConfig config) {
        PlayerBountyData data = players.computeIfAbsent(playerId, PlayerBountyData::new);
        data.reset(config, server.getOverworld().getTimeOfDay(), selectionSalt);
        markDirty();
    }

    public void rerollPlayer(
            ServerPlayerEntity player,
            BountyConfig config,
            boolean rerollDaily,
            boolean rerollWeekly) {
        PlayerBountyData data = getOrCreatePlayer(player, config);
        data.reroll(config, selectionSalt, rerollDaily, rerollWeekly);
        markDirty();
    }

    /**
     * Used after reward claims where immediate persistence matters.
     */
    public void saveNow(MinecraftServer server) {
        markDirty();
        server.getOverworld().getPersistentStateManager().save();
    }

    private NbtCompound toNbt() {
        NbtCompound nbt = new NbtCompound();
        nbt.putLong("SelectionSalt", selectionSalt);
        NbtList playerList = new NbtList();
        players.values().stream()
                .sorted((left, right) -> left.getPlayerId().compareTo(right.getPlayerId()))
                .forEach(player -> playerList.add(player.toNbt()));
        nbt.put("Players", playerList);
        return nbt;
    }

    private static BountyStateManager fromNbt(NbtCompound nbt) {
        BountyStateManager state = new BountyStateManager();
        if (nbt.contains("SelectionSalt")) {
            state.selectionSalt = nbt.getLong("SelectionSalt", 0L);
        } else {
            // Old worlds receive a salt without invalidating any legacy progress.
            state.markDirty();
        }
        NbtList playerList = nbt.getListOrEmpty("Players");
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
