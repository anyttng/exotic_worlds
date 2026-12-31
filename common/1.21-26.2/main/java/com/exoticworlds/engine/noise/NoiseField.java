package com.exoticworlds.engine.noise;

import com.exoticworlds.engine.noise.GenerationFoldContext.Context;

public interface NoiseField {
    double sample(Context context, double x, double y, double z);

    double sampleWarped(Context context, int blockX, double y, int blockZ, double shiftX, double shiftZ,
            double warpDivisor);
}
