package com.exoticworlds.engine.noise.check;

import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;

@FunctionalInterface
interface NoiseBiomes {
    Holder<Biome> getNoiseBiome(int quartX, int quartY, int quartZ);
}
