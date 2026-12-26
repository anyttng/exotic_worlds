package com.exoticworlds.core.fold;

import com.exoticworlds.core.option.ShapeOptions;
import com.exoticworlds.core.world.FlatShape;
import com.exoticworlds.core.world.ShapeModel;

public final class WorldFolds {
    public static final WorldFold NOOP = of(FlatShape.rectangle());

    public static WorldFold of(ShapeModel shape) {
        return of(shape, ShapeOptions.DEFAULT);
    }

    public static WorldFold of(ShapeModel shape, ShapeOptions options) {
        return shape.createFold(options);
    }

    private WorldFolds() {
    }
}
