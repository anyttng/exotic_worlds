package com.exoticworlds.engine.mechanics;

import org.jspecify.annotations.Nullable;

import com.exoticworlds.engine.noise.CompiledOctaves;
import com.exoticworlds.engine.noise.NoiseFrame;

import net.minecraft.world.level.levelgen.synth.NoiseStack;

public interface ShapeNoise {
    CompiledOctaves compileOctaves(NoiseFrame frame, double scale, double @Nullable [] layerFactors, NoiseStack stack);

    CompiledOctaves compileContextOctaves(double scale, NoiseStack stack);
}
