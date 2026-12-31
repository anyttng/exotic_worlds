package com.exoticworlds.engine.noise;

import com.exoticworlds.engine.noise.GenerationFoldContext.Context;

public interface ShiftField {
    double sample(Context context, int blockX, int blockZ);
}
