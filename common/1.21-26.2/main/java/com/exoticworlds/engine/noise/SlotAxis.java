package com.exoticworlds.engine.noise;

import com.exoticworlds.engine.noise.GenerationFoldContext.Context;

public enum SlotAxis {
    X,
    Z,
    NONE;

    public boolean hasWorldAxis() {
        return this != NONE;
    }

    // mc/26.2: the shift noise mixin scales an unwrapped slot through it.
    public double samplerInput(double coord, double uniformScale) {
        return hasWorldAxis() ? coord : coord * uniformScale;
    }

    public double getDivisor(Context context) {
        return switch (this) {
            case X -> context.getXDivisor();
            case Z -> context.getZDivisor();
            case NONE -> NoiseConstants.UNDIVIDED;
        };
    }
}
