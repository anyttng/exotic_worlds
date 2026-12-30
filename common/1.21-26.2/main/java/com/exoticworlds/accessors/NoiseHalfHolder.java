package com.exoticworlds.accessors;

import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.engine.noise.NoiseOrigin;

import it.unimi.dsi.fastutil.doubles.DoubleList;

public interface NoiseHalfHolder {
    void exotic_worlds$setNoiseOrigin(NoiseOrigin origin, boolean isSecondHalf);

    DoubleList exotic_worlds$octaveFactorsAt(WorldFold fold, double baseScale, double verticalShare);
}
