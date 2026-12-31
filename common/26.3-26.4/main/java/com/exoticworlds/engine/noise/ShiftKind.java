package com.exoticworlds.engine.noise;

public enum ShiftKind {
    SHIFT(NoiseConstants.SHIFT_SCALE, false),
    SHIFT_A(ShiftKind.NO_Y_SCALE, false),
    SHIFT_B(ShiftKind.NO_Y_SCALE, true);

    public static final float AMPLITUDE_BLOCKS = (float) NoiseConstants.SHIFT_AMPLITUDE_BLOCKS;

    private static final double NO_Y_SCALE = 0.0;

    private final double yScale;

    private final boolean isTransposed;

    ShiftKind(double yScale, boolean isTransposed) {
        this.yScale = yScale;
        this.isTransposed = isTransposed;
    }

    public double getYScale() {
        return this.yScale;
    }

    public boolean isTransposed() {
        return this.isTransposed;
    }
}
