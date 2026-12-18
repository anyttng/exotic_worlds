package com.exoticworlds.engine.noise.check;

import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

import com.exoticworlds.core.fold.WorldFold;

import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.RandomState;

record PeriodicityProbe(ServerLevel level, ChunkGenerator generator, RandomState randomState,
        Climate.Sampler sampler, WorldFold fold, List<SeamPassage> passages) {
    static PeriodicityProbe of(ServerLevel level, ChunkGenerator generator, RandomState randomState, WorldFold fold,
            List<SeamPassage> passages) {
        return new PeriodicityProbe(level, generator, randomState, randomState.sampler(), fold, passages);
    }

    Holder<Biome> getNoiseBiome(int quartX, int quartY, int quartZ) {
        return this.generator.getBiomeSource().getNoiseBiome(quartX, quartY, quartZ, this.sampler);
    }

    List<SeamVerdict.Break> causesOf(Map<SeamField, List<SeamCauseSearch.Point>> broken, SeamPassage passage) {
        return SeamCauseSearch.causesOf(broken, passage, this.randomState, this.fold, this.generator.getBiomeSource());
    }

    Predicate<SeamCauseSearch.Point> densityDifference(SeamPassage passage) {
        DensityFunction density = this.randomState.router().finalDensity();
        return point -> passage.isDifferentAt(density, this.fold, point);
    }
}
