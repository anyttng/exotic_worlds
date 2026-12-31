package com.exoticworlds.shape.cuboid.stretch.client;

import org.jspecify.annotations.Nullable;

import com.exoticworlds.shape.cuboid.stretch.DrawnPlace;

public interface PlacedRenderState {
    @Nullable DrawnPlace exotic_worlds$getDrawnPlace();

    void exotic_worlds$setDrawnPlace(@Nullable DrawnPlace place);
}
