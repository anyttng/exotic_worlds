package com.exoticworlds.accessors;

import com.exoticworlds.engine.noise.GenerationFoldContext.Context;

import net.minecraft.world.level.levelgen.DensityFunction;

public interface WrappedBlendedNoise {
    double exotic_worlds$sampleWrapped(Context context, DensityFunction.FunctionContext point);
}
