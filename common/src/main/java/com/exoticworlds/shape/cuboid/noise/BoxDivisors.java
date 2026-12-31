package com.exoticworlds.shape.cuboid.noise;

import com.exoticworlds.engine.noise.NoiseConstants;
import com.exoticworlds.engine.noise.NoiseDivisors;

public record BoxDivisors(double a, double b, double c) implements NoiseDivisors {
    public static final BoxDivisors UNDIVIDED = new BoxDivisors(NoiseConstants.UNDIVIDED, NoiseConstants.UNDIVIDED,
            NoiseConstants.UNDIVIDED);

    static BoxDivisors of(NoiseDivisors divisors) {
        if (divisors instanceof BoxDivisors boxDivisors) {
            return boxDivisors;
        }

        if (!divisors.isUndivided()) {
            throw new IllegalArgumentException("A cuboid divides its noise per box edge, got " + divisors);
        }

        return UNDIVIDED;
    }

    @Override
    public boolean isUndivided() {
        return this.a == NoiseConstants.UNDIVIDED
                && this.b == NoiseConstants.UNDIVIDED
                && this.c == NoiseConstants.UNDIVIDED;
    }
}
