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
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.RandomState;

record PeriodicityProbe(ServerLevel level, ChunkGenerator generator, RandomState randomState,
        Climate.Sampler sampler, WorldFold fold, SeamPassages passages) {
    static PeriodicityProbe of(ServerLevel level, ChunkGenerator generator, RandomState randomState, WorldFold fold,
            SeamPassages passages) {
        return new PeriodicityProbe(level, generator, randomState, randomState.sampler(), fold, passages);
    }

    Holder<Biome> getNoiseBiome(int quartX, int quartY, int quartZ) {
        return this.generator.getBiomeSource().getNoiseBiome(quartX, quartY, quartZ, this.sampler);
    }

    List<SeamVerdict.Break> causesOf(Map<SeamField, List<SeamPoint>> broken, SeamPassage passage) {
        return SeamCauseSearch.causesOf(broken, passage, this.randomState, this.fold, this.generator.getBiomeSource());
    }

    Predicate<SeamPoint> densityDifference(SeamPassage passage) {
        DensityFunction density = this.randomState.router().finalDensity();
        return point -> SeamCauseSearch.isDifferentAcross(passage, density, this.fold, point);
    }
}
