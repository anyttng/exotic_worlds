package com.exoticworlds.engine.noise;

import net.minecraft.core.Holder;
import net.minecraft.world.level.levelgen.densityfunction.DensityFunction;
import net.minecraft.world.level.levelgen.synth.NoiseStack;
import net.minecraft.world.level.levelgen.synth.NormalNoise;

public record NoiseRequest(Holder<NormalNoise> noise, NoiseStack stack, double xzScale, double vanillaXzScale,
        double yScale, DensityFunction shiftX, DensityFunction shiftY, DensityFunction shiftZ) {
}
