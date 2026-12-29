package com.exoticworlds.engine.mechanics;

import org.jspecify.annotations.Nullable;

import com.exoticworlds.engine.noise.CompiledOctaves;
import com.exoticworlds.engine.noise.EndIslandField;
import com.exoticworlds.engine.noise.NoiseFrame;
import com.exoticworlds.engine.noise.SimplexField;

import net.minecraft.world.level.levelgen.synth.NoiseStack;
import net.minecraft.world.level.levelgen.synth.SimplexNoise;

public interface ShapeNoise {
    CompiledOctaves compileOctaves(NoiseFrame frame, double scale, double @Nullable [] layerFactors, NoiseStack stack);

    CompiledOctaves compileContextOctaves(double scale, NoiseStack stack);

    SimplexField createSimplexField(double scale, SimplexNoise noise);

    EndIslandField createEndIslandField(SimplexNoise islandNoise);
}
