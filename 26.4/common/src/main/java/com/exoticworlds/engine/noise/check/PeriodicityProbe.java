package com.exoticworlds.engine.noise.check;

import java.util.List;
import java.util.Map;

import com.exoticworlds.core.fold.WorldFold;

import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.biome.NoiseBiomeResolver;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.densityfunction.SamplerContext;

record PeriodicityProbe(ServerLevel level, ChunkGenerator generator, RandomState randomState,
        Climate.Sampler sampler, NoiseBiomeResolver biomes, WorldFold fold, List<SeamCauseSearch.Lap> laps) {
    static PeriodicityProbe of(ServerLevel level, ChunkGenerator generator, RandomState randomState, WorldFold fold,
            List<SeamCauseSearch.Lap> laps) {
        Climate.Sampler sampler = randomState.createClimateSampler(SamplerContext.EMPTY_UNCACHED);
        return new PeriodicityProbe(level, generator, randomState, sampler,
                generator.getBiomeSource().createResolver(sampler), fold, laps);
    }

    Holder<Biome> getNoiseBiome(int quartX, int quartY, int quartZ) {
        return this.biomes.getNoiseBiome(quartX, quartY, quartZ);
    }

    List<SeamVerdict.Break> causesOf(Map<SeamField, List<SeamCauseSearch.Point>> broken, SeamCauseSearch.Lap lap) {
        return SeamCauseSearch.causesOf(broken, lap, this.randomState, this.generator.getBiomeSource());
    }
}
