package com.exoticworlds.engine.noise;

public record NoiseFrame(SlotAxes axes, NoiseDivisors divisors, double verticalShare) {
    public static final NoiseFrame UNDECLARED = new NoiseFrame(SlotAxes.DEFAULT, NoiseDivisors.UNDIVIDED,
            GenerationFoldContext.UNDECLARED_VERTICAL_SHARE);

    public boolean isDefault() {
        return this.axes == SlotAxes.DEFAULT && this.divisors.isUndivided();
    }
}
