package com.exoticworlds.engine.noise.check;

import java.util.List;
import java.util.Map;

import com.exoticworlds.core.fold.WorldFold;

import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;

record PeriodicityProbe(ServerLevel level, ChunkGenerator generator, RandomState randomState,
        Climate.Sampler sampler, WorldFold fold, List<SeamCauseSearch.Lap> laps) {
    static PeriodicityProbe of(ServerLevel level, ChunkGenerator generator, RandomState randomState, WorldFold fold,
            List<SeamCauseSearch.Lap> laps) {
        return new PeriodicityProbe(level, generator, randomState, randomState.sampler(), fold, laps);
    }

    Holder<Biome> getNoiseBiome(int quartX, int quartY, int quartZ) {
        return this.generator.getBiomeSource().getNoiseBiome(quartX, quartY, quartZ, this.sampler);
    }

    List<SeamVerdict.Break> causesOf(Map<SeamField, List<SeamCauseSearch.Point>> broken, SeamCauseSearch.Lap lap) {
        return SeamCauseSearch.causesOf(broken, lap, this.randomState, this.fold, this.generator.getBiomeSource());
    }
}
