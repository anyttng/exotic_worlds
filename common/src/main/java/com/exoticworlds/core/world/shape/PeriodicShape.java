package com.exoticworlds.core.world.shape;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.Direction;

public interface PeriodicShape extends ShapeModel {

    static @Nullable PeriodicShape of(@Nullable ShapeModel shape) {
        return shape instanceof PeriodicShape periodic ? periodic : null;
    }

    boolean isLooped(Direction.Axis axis);

    int getWidthChunks(Direction.Axis axis);
}
