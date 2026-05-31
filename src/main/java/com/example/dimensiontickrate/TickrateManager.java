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
    public static final int DEFAULT_TICKRATE = 20;
    public static final int MIN_TICKRATE = 1;
    public static final int MAX_TICKRATE = 1000;
    private static final int PLAYER_KEEPALIVE_TICK_INTERVAL = 5;

    private static final Map<MinecraftServer, TickrateManager> MANAGERS = new ConcurrentHashMap<>();

    private final MinecraftServer server;
    private final Map<ResourceKey<Level>, Long> attemptedTicks = new HashMap<>();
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

    public int getTickrate(ResourceKey<Level> dimension) {
        Integer configured = ensureSavedData().tickrates().get(dimension);
        return configured == null ? DEFAULT_TICKRATE : configured;
    }

    public boolean hasConfiguredTickrate(ResourceKey<Level> dimension) {
        return ensureSavedData().tickrates().containsKey(dimension);
    }

    public Map<ResourceKey<Level>, Integer> configuredTickrates() {
        return Collections.unmodifiableMap(ensureSavedData().tickrates());
    }

    public void setTickrate(ResourceKey<Level> dimension, int value) {
        validateTickrate(value);
        DimensionTickrateSavedData data = ensureSavedData();
        data.tickrates().put(dimension, value);
        data.setDirty();
        DimensionTickrateMod.LOGGER.info("Set tickrate for {} to {}.", dimension.location(), value);
    }

    public void resetTickrate(ResourceKey<Level> dimension) {
        DimensionTickrateSavedData data = ensureSavedData();
        data.tickrates().remove(dimension);
        data.setDirty();
        attemptedTicks.remove(dimension);
        DimensionTickrateMod.LOGGER.info("Reset tickrate for {} to default {}.", dimension.location(), DEFAULT_TICKRATE);
    }

    public void logConfiguredTickrates() {
        Map<ResourceKey<Level>, Integer> tickrates = ensureSavedData().tickrates();
        if (tickrates.isEmpty()) {
            DimensionTickrateMod.LOGGER.info("No dimension tickrates configured. All dimensions use {}.", DEFAULT_TICKRATE);
            return;
        }

        tickrates.forEach((dimension, value) -> DimensionTickrateMod.LOGGER.info("Configured tickrate: {} = {}", dimension.location(), value));
    }

    private boolean shouldSkip(ServerLevel level) {
        ResourceKey<Level> dimension = level.dimension();
        if (!hasConfiguredTickrate(dimension)) {
            return false;
        }

        int tickrate = getTickrate(dimension);
        validateTickrate(tickrate);

        if (tickrate <= 1) {
            return false;
        }

        long attempted = attemptedTicks.merge(dimension, 1L, Long::sum);
        return attempted % tickrate != 0L;
    }

    private void tickPlayersIfNeeded(ServerLevel level) {
        long attempted = attemptedTicks.getOrDefault(level.dimension(), 0L);
        int tickrate = getTickrate(level.dimension());
        int interval = Math.min(tickrate, PLAYER_KEEPALIVE_TICK_INTERVAL);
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

    private static void validateTickrate(int value) {
        if (value < MIN_TICKRATE || value > MAX_TICKRATE) {
            throw new IllegalArgumentException("Tickrate must be between " + MIN_TICKRATE + " and " + MAX_TICKRATE + ".");
        }
    }
}
