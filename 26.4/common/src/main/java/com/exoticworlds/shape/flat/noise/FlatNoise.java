package com.exoticworlds.shape.flat.noise;

import org.jspecify.annotations.Nullable;

import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.engine.mechanics.ShapeNoise;
import com.exoticworlds.engine.noise.CompiledOctaves;
import com.exoticworlds.engine.noise.EndIslandField;
import com.exoticworlds.engine.noise.NoiseFrame;
import com.exoticworlds.engine.noise.SimplexField;

import net.minecraft.world.level.levelgen.synth.NoiseStack;
import net.minecraft.world.level.levelgen.synth.SimplexNoise;

public record FlatNoise(WorldFold fold) implements ShapeNoise {
    @Override
    public CompiledOctaves compileOctaves(NoiseFrame frame, double scale, double @Nullable [] layerFactors,
            NoiseStack stack) {
        return PeriodicOctaveSampler.compile(this.fold, frame, scale, layerFactors, stack);
    }

    @Override
    public CompiledOctaves compileContextOctaves(double scale, NoiseStack stack) {
        CompiledOctaves octaves = compileOctaves(NoiseFrame.UNDECLARED, scale, null, stack);
        return octaves.isIndexable() ? octaves : new VanillaAtFoldOctaves(this.fold.getBlockLattice(), stack, scale);
    }

    @Override
    public SimplexField createSimplexField(double scale, SimplexNoise noise) {
        return SimplexLattice.of(this.fold, scale);
    }

    @Override
    public EndIslandField createEndIslandField(SimplexNoise islandNoise) {
        return new PeriodicEndIslands(this.fold.getChunkLattice(), islandNoise);
    }
}
