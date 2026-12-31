package com.exoticworlds.engine.gen;

import org.jspecify.annotations.Nullable;

import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.dimension.LevelStem;

final class StoredDimensions {
    static @Nullable LevelStem getStem(MinecraftServer server, ResourceKey<LevelStem> key) {
        return server.getWorldGenSettings().dimensions().get(key).orElse(null);
    }

    static void setDirty(MinecraftServer server) {
        server.getWorldGenSettings().setDirty();
    }

    private StoredDimensions() {
    }
}
