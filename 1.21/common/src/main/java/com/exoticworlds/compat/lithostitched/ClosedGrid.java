package com.exoticworlds.compat.lithostitched;

import org.jspecify.annotations.Nullable;

import com.exoticworlds.core.fold.WorldFold;

import dev.worldgen.lithostitched.impl.worldgen.densityfunction.CellularDensityFunction;

public record ClosedGrid(WorldFold fold, @Nullable CellLap lap,
        CellularDensityFunction.GridDimensions dimensions) {
    public static ClosedGrid of(WorldFold fold, CellularDensityFunction.GridDimensions dimensions) {
        CellLap lap = CellLap.of(fold, dimensions.horizontal());
        if (lap == null) {
            return new ClosedGrid(fold, null, dimensions);
        }

        return new ClosedGrid(fold, lap, new CellularDensityFunction.GridDimensions(lap.widthBlocks(),
                dimensions.vertical()));
    }
}
