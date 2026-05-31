package com.example.dimensiontickrate;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;

public final class DimensionTickrateEvents {
    @SubscribeEvent
    public void onRegisterCommands(RegisterCommandsEvent event) {
        TickrateCommands.register(event.getDispatcher(), event.getBuildContext());
    }

    @SubscribeEvent
    public void onServerStarted(ServerStartedEvent event) {
        DimensionTickrateMod.LOGGER.info("Dimension Tickrate loaded. Default per-dimension tickrate is {}.", TickrateManager.DEFAULT_TICKRATE);
        TickrateManager.get(event.getServer()).logConfiguredTickrates();
    }

    @SubscribeEvent
    public void onLevelTick(LevelTickEvent.Pre event) {
        TickrateManager.onObservedLevelTick(event.getLevel());
    }
}
