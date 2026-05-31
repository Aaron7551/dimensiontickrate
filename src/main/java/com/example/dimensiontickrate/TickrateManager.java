package com.example.dimensiontickrate;

import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class TickrateManager {
    public static final int DEFAULT_TPS = 20;
    public static final int MIN_TPS = 1;
    public static final int MAX_TPS = 20;
    private static final int PLAYER_KEEPALIVE_TICK_INTERVAL = 5;

    private static final Map<MinecraftServer, TickrateManager> MANAGERS = new ConcurrentHashMap<>();

    private final MinecraftServer server;
    private final Map<ResourceKey<Level>, Long> attemptedTicks = new HashMap<>();
    private final Map<ResourceKey<Level>, Integer> tickCredits = new HashMap<>();
    private DimensionTickrateSavedData savedData;

    private TickrateManager(MinecraftServer server) {
        this.server = server;
    }

    public static TickrateManager get(MinecraftServer server) {
        return MANAGERS.computeIfAbsent(server, TickrateManager::new);
    }

    public static void onObservedLevelTick(net.minecraft.world.level.Level level) {
        if (level instanceof ServerLevel serverLevel) {
            get(serverLevel.getServer()).ensureSavedData();
        }
    }

    public static boolean shouldSkipFullTick(ServerLevel level) {
        return get(level.getServer()).shouldSkip(level);
    }

    public static void tickPlayersDuringSkippedLevelTick(ServerLevel level) {
        get(level.getServer()).tickPlayersIfNeeded(level);
    }

    public int getTps(ResourceKey<Level> dimension) {
        Integer configured = ensureSavedData().tickrates().get(dimension);
        return configured == null ? DEFAULT_TPS : configured;
    }

    public boolean hasConfiguredTickrate(ResourceKey<Level> dimension) {
        return ensureSavedData().tickrates().containsKey(dimension);
    }

    public Map<ResourceKey<Level>, Integer> configuredTickrates() {
        return Collections.unmodifiableMap(ensureSavedData().tickrates());
    }

    public void setTickrate(ResourceKey<Level> dimension, int tps) {
        validateTps(tps);
        DimensionTickrateSavedData data = ensureSavedData();
        data.tickrates().put(dimension, tps);
        data.setDirty();
        DimensionTickrateMod.LOGGER.info("Set tickrate for {} to {} TPS.", dimension.location(), tps);
    }

    public void resetTickrate(ResourceKey<Level> dimension) {
        DimensionTickrateSavedData data = ensureSavedData();
        data.tickrates().remove(dimension);
        data.setDirty();
        attemptedTicks.remove(dimension);
        tickCredits.remove(dimension);
        DimensionTickrateMod.LOGGER.info("Reset tickrate for {} to default {} TPS.", dimension.location(), DEFAULT_TPS);
    }

    public void logConfiguredTickrates() {
        Map<ResourceKey<Level>, Integer> tickrates = ensureSavedData().tickrates();
        if (tickrates.isEmpty()) {
            DimensionTickrateMod.LOGGER.info("No dimension tickrates configured. All dimensions use vanilla {} TPS.", DEFAULT_TPS);
            return;
        }

        tickrates.forEach((dimension, value) -> DimensionTickrateMod.LOGGER.info("Configured tickrate: {} = {} TPS", dimension.location(), value));
    }

    private boolean shouldSkip(ServerLevel level) {
        ResourceKey<Level> dimension = level.dimension();
        if (!hasConfiguredTickrate(dimension)) {
            return false;
        }

        int tps = getTps(dimension);
        validateTps(tps);

        if (tps >= DEFAULT_TPS) {
            return false;
        }

        attemptedTicks.merge(dimension, 1L, Long::sum);
        int credits = tickCredits.merge(dimension, tps, Integer::sum);
        if (credits >= DEFAULT_TPS) {
            tickCredits.put(dimension, credits - DEFAULT_TPS);
            return false;
        }
        return true;
    }

    private void tickPlayersIfNeeded(ServerLevel level) {
        long attempted = attemptedTicks.getOrDefault(level.dimension(), 0L);
        int tps = getTps(level.dimension());
        int interval = Math.min(keepaliveIntervalForTps(tps), PLAYER_KEEPALIVE_TICK_INTERVAL);
        if (interval <= 1 || attempted % interval != 0L) {
            return;
        }

        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (player.level() == level && !player.isRemoved()) {
                player.tick();
            }
        }
    }

    private DimensionTickrateSavedData ensureSavedData() {
        if (savedData == null) {
            savedData = DimensionTickrateSavedData.get(server);
        }
        return savedData;
    }

    public static int migrateLegacyIntervalToTps(int value) {
        if (value >= MIN_TPS && value <= MAX_TPS) {
            return value;
        }
        return Math.max(MIN_TPS, Math.min(MAX_TPS, DEFAULT_TPS / Math.max(1, value)));
    }

    private static int keepaliveIntervalForTps(int tps) {
        return Math.max(1, Math.round((float) DEFAULT_TPS / tps));
    }

    private static void validateTps(int value) {
        if (value < MIN_TPS || value > MAX_TPS) {
            throw new IllegalArgumentException("Tickrate must be between " + MIN_TPS + " and " + MAX_TPS + " TPS.");
        }
    }
}
