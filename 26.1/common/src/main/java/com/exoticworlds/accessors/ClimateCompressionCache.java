package com.exoticworlds.accessors;

import org.jspecify.annotations.Nullable;

import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.shape.feature.compactbiomes.ClimateCompression.Resolved;

import it.unimi.dsi.fastutil.doubles.DoubleList;

public interface ClimateCompressionCache {
    @Nullable Resolved exotic_worlds$getClimateCompression();

    void exotic_worlds$setClimateCompression(Resolved resolved);

    DoubleList exotic_worlds$octaveFactorsAt(WorldFold fold, double baseScale, double verticalShare);
}
