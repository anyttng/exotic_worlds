package com.exoticworlds.engine.noise;

public interface OctaveField {
    double sample(double x, double y, double z, double yScale, double yFudge, boolean shouldUseNoiseOrigin);
}
