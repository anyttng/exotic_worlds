package com.exoticworlds.engine.noise;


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
}
