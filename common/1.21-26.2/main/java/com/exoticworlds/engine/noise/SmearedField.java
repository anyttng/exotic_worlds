package com.exoticworlds.engine.noise;

import com.exoticworlds.engine.noise.GenerationFoldContext.Context;

public interface SmearedField {
    double sample(Context context, int blockX, double y, int blockZ, double yScale);
}
