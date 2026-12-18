package com.exoticworlds.engine.seam;

import net.minecraft.commands.arguments.coordinates.WorldCoordinate;

public final class WorldCoordinates {
    public static double getAbsoluteValue(WorldCoordinate coordinate) {
        return coordinate.get(0.0);
    }

    private WorldCoordinates() {
    }
}
