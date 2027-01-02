package com.exoticworlds.core.fold;

import java.util.ServiceLoader;

import com.exoticworlds.core.option.ShapeOptions;
import com.exoticworlds.core.world.shape.ShapeModel;

public final class WorldFolds {
    public static final WorldFold NOOP = createUnwrappedFold();

    public static WorldFold of(ShapeModel shape) {
        return of(shape, ShapeOptions.DEFAULT);
    }

    public static WorldFold of(ShapeModel shape, ShapeOptions options) {
        return shape.createFold(options);
    }

    private static WorldFold createUnwrappedFold() {
        return ServiceLoader.load(UnwrappedFoldProvider.class, UnwrappedFoldProvider.class.getClassLoader())
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("No provider of the unwrapped fold"))
                .createUnwrappedFold();
    }

    private WorldFolds() {
    }
}
