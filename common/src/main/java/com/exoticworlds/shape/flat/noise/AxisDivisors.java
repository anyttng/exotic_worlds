package com.exoticworlds.shape.flat.noise;

import com.exoticworlds.engine.noise.NoiseConstants;
import com.exoticworlds.engine.noise.NoiseDivisors;
import com.exoticworlds.engine.noise.SlotAxis;

public record AxisDivisors(double x, double z) implements NoiseDivisors {
    private static final AxisDivisors UNDIVIDED =
            new AxisDivisors(NoiseConstants.UNDIVIDED, NoiseConstants.UNDIVIDED);

    public static AxisDivisors of(NoiseDivisors divisors) {
        if (divisors instanceof AxisDivisors axisDivisors) {
            return axisDivisors;
        }

        if (!divisors.isUndivided()) {
            throw new IllegalArgumentException("A flat shape divides its noise per axis, got " + divisors);
        }

        return UNDIVIDED;
    }

    public double along(SlotAxis axis) {
        return switch (axis) {
            case X -> this.x;
            case Z -> this.z;
            case NONE -> NoiseConstants.UNDIVIDED;
        };
    }

    @Override
    public boolean isUndivided() {
        return this.x == NoiseConstants.UNDIVIDED && this.z == NoiseConstants.UNDIVIDED;
    }
}
