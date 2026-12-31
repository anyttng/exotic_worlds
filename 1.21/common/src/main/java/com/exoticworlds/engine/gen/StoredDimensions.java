package com.exoticworlds.engine.gen;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.dimension.LevelStem;

final class StoredDimensions {
    static @Nullable LevelStem getStem(MinecraftServer server, ResourceKey<LevelStem> key) {
        return server.registryAccess().registryOrThrow(Registries.LEVEL_STEM).get(key);
    }

    static void setDirty(MinecraftServer server) {
    }

    private StoredDimensions() {
    }
}
