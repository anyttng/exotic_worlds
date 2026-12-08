package com.exoticworlds.engine.gen;

import net.minecraft.core.HolderGetter;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.RandomState;

public final class RandomStates {
    public static RandomState create(HolderGetter.Provider holders, NoiseGeneratorSettings settings, long seed) {
        return RandomState.create(holders.lookupOrThrow(Registries.NOISE), seed, settings);
    }

    private RandomStates() {
    }
}
