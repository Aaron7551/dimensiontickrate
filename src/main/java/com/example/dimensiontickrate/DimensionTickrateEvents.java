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
        DimensionTickrateMod.LOGGER.info("Dimension Tickrate loaded. Unconfigured dimensions use vanilla {} TPS.", TickrateManager.DEFAULT_TPS);
        TickrateManager.get(event.getServer()).logConfiguredTickrates();
    }

    @SubscribeEvent
    public void onLevelTick(LevelTickEvent.Pre event) {
        TickrateManager.onObservedLevelTick(event.getLevel());
    }
}
