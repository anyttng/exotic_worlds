package com.exoticworlds.engine.gen;

import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.RandomState;

public final class RandomStates {
    public static RandomState create(ServerLevel level, NoiseGeneratorSettings shaped, long seed) {
        return RandomState.createForGenerator(level.registryAccess().lookupOrThrow(Registries.NOISE), seed,
                level.getChunkSource().getGenerator(), level);
    }

    private RandomStates() {
    }
}
