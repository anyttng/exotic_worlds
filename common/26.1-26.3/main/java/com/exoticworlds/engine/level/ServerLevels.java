package com.exoticworlds.engine.level;

import java.util.List;

import com.exoticworlds.mixin.MinecraftServerAccessor;

import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.storage.DerivedLevelData;
import net.minecraft.world.level.storage.WorldData;

public final class ServerLevels {
    public static ServerLevel createDerived(MinecraftServer server, ResourceKey<Level> dimension, LevelStem stem) {
        MinecraftServerAccessor access = (MinecraftServerAccessor) server;
        WorldData worldData = server.getWorldData();
        return new ServerLevel(server, access.exotic_worlds$getExecutor(), access.exotic_worlds$getStorageSource(),
                new DerivedLevelData(worldData, worldData.overworldData()), dimension, stem, worldData.isDebugWorld(),
                BiomeManager.obfuscateSeed(server.getWorldGenSettings().options().seed()), List.of(), false);
    }

    private ServerLevels() {
    }
}
