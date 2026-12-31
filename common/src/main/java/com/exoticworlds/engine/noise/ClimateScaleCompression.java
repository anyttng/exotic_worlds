package com.exoticworlds.engine.noise;

public final class ClimateScaleCompression {
    public static final double NO_COMPRESSION = 1.0;

    public static final double CELLS_PER_LAP = 1.5;

    public static double fittedToCells(double cellsPerLap) {
        return cellsPerLap <= 0.0 || cellsPerLap >= CELLS_PER_LAP
                ? NO_COMPRESSION
                : CELLS_PER_LAP / cellsPerLap;
    }

    private ClimateScaleCompression() {
    }
}
