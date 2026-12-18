package com.exoticworlds.engine.level;

import java.io.IOException;
import java.io.UncheckedIOException;

import com.exoticworlds.mixin.MinecraftServerAccessor;
import com.exoticworlds.platform.Platforms;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.dimension.LevelStem;

public final class LevelRebuild {
    public static ServerLevel rebuild(MinecraftServer server, ServerLevel old) {
        ResourceKey<Level> dimension = old.dimension();
        LevelStem stem = server.registryAccess().lookupOrThrow(Registries.LEVEL_STEM)
                .getValueOrThrow(Registries.levelToLevelStem(dimension));
        close(server, old);
        ServerLevel fresh = ServerLevels.createDerived(server, dimension, stem);
        ((MinecraftServerAccessor) server).exotic_worlds$getLevels().put(dimension, fresh);
        Platforms.get().postLevelLoad(server, fresh);
        fresh.getWorldBorder().setAbsoluteMaxSize(server.getAbsoluteMaxWorldSize());
        server.getPlayerList().addWorldborderListener(fresh);
        return fresh;
    }

    private static void close(MinecraftServer server, ServerLevel level) {
        try {
            level.close();
        } catch (IOException failed) {
            throw new UncheckedIOException("Could not close " + level.dimension().identifier() + " to rebuild it", failed);
        }

        Platforms.get().postLevelUnload(server, level);
    }

    private LevelRebuild() {
    }
}
