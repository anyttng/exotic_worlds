package com.exoticworlds.shape.flat.fold;

import com.exoticworlds.core.fold.WorldFolds;
import com.exoticworlds.core.option.ShapeOptions;
import com.exoticworlds.shape.flat.model.FlatShape;

public final class PeriodicFolds {
    public static final PeriodicFold NOOP = PeriodicFold.require(WorldFolds.NOOP);

    public static PeriodicFold of(FlatShape shape) {
        return of(shape, ShapeOptions.DEFAULT);
    }

    public static PeriodicFold of(FlatShape shape, ShapeOptions options) {
        return PeriodicFold.require(WorldFolds.of(shape, options));
    }

    private PeriodicFolds() {
    }
}
