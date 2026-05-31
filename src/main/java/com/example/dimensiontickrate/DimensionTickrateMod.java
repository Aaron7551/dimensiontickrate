package com.example.dimensiontickrate;

import com.mojang.logging.LogUtils;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import org.slf4j.Logger;

@Mod(DimensionTickrateMod.MOD_ID)
public final class DimensionTickrateMod {
    public static final String MOD_ID = "dimensiontickrate";
    public static final Logger LOGGER = LogUtils.getLogger();

    public DimensionTickrateMod(IEventBus modEventBus) {
        NeoForge.EVENT_BUS.register(new DimensionTickrateEvents());
    }
}
