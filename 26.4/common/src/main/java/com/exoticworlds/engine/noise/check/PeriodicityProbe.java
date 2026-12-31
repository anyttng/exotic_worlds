package com.exoticworlds.engine.noise.check;

import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.engine.mechanics.SeamPassage;
import com.exoticworlds.engine.mechanics.SeamPassages;
import com.exoticworlds.engine.mechanics.SeamPoint;

import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.biome.NoiseBiomeResolver;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.densityfunction.DensitySampler;
import net.minecraft.world.level.levelgen.densityfunction.SamplerContext;

record PeriodicityProbe(ServerLevel level, ChunkGenerator generator, RandomState randomState,
        Climate.Sampler sampler, NoiseBiomeResolver biomes, WorldFold fold, SeamPassages passages) {
    static PeriodicityProbe of(ServerLevel level, ChunkGenerator generator, RandomState randomState, WorldFold fold,
            SeamPassages passages) {
        Climate.Sampler sampler = randomState.createClimateSampler(SamplerContext.EMPTY_UNCACHED);
        return new PeriodicityProbe(level, generator, randomState, sampler,
                generator.getBiomeSource().createResolver(sampler), fold, passages);
    }

    Holder<Biome> getNoiseBiome(int quartX, int quartY, int quartZ) {
        return this.biomes.getNoiseBiome(quartX, quartY, quartZ);
    }

    List<SeamVerdict.Break> causesOf(Map<SeamField, List<SeamPoint>> broken, SeamPassage passage) {
        return SeamCauseSearch.causesOf(broken, passage, this.randomState, this.generator.getBiomeSource());
    }

    Predicate<SeamPoint> densityDifference(SeamPassage passage) {
        DensitySampler density = this.randomState.getSampler(this.randomState.router.finalDensity());
        return point -> SeamCauseSearch.isDifferentAcross(passage, density, point);
    }
}
