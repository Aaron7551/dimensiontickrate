package com.example.dimensiontickrate;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashMap;
import java.util.Map;

public final class DimensionTickrateSavedData extends SavedData {
    private static final String DATA_NAME = DimensionTickrateMod.MOD_ID + "_settings";
    private static final String TICKRATES_KEY = "Tickrates";

    private final Map<ResourceKey<Level>, Integer> tickrates = new HashMap<>();

    public static DimensionTickrateSavedData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(
                new SavedData.Factory<>(DimensionTickrateSavedData::new, DimensionTickrateSavedData::load, null),
                DATA_NAME
        );
    }

    public Map<ResourceKey<Level>, Integer> tickrates() {
        return tickrates;
    }

    public static DimensionTickrateSavedData load(CompoundTag tag, HolderLookup.Provider registries) {
        DimensionTickrateSavedData data = new DimensionTickrateSavedData();
        CompoundTag tickrateTag = tag.getCompound(TICKRATES_KEY);

        for (String key : tickrateTag.getAllKeys()) {
            ResourceLocation location = ResourceLocation.tryParse(key);
            int value = tickrateTag.getInt(key);
            if (location != null && value >= TickrateManager.MIN_TICKRATE && value <= TickrateManager.MAX_TICKRATE) {
                data.tickrates.put(ResourceKey.create(Registries.DIMENSION, location), value);
            }
        }

        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        CompoundTag tickrateTag = new CompoundTag();
        tickrates.forEach((dimension, value) -> tickrateTag.putInt(dimension.location().toString(), value));
        tag.put(TICKRATES_KEY, tickrateTag);
        return tag;
    }
}
