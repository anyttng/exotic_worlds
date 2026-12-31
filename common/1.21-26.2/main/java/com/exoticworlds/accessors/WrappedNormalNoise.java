package com.exoticworlds.accessors;

import com.exoticworlds.engine.noise.GenerationFoldContext.Context;
import com.exoticworlds.engine.noise.NoiseField;

public interface WrappedNormalNoise {
    NoiseField exotic_worlds$getField(Context context);

    double exotic_worlds$sampleWrapped(Context context, double x, double y, double z);
}
