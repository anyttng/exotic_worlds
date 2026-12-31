package com.exoticworlds.engine.noise;

import com.exoticworlds.engine.noise.GenerationFoldContext.Context;

import net.minecraft.world.level.levelgen.DensityFunction;

public interface WarpField {
    double sample(Context context, DensityFunction.FunctionContext at, double y);
}
