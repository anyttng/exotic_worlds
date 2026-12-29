package com.exoticworlds.engine.noise;

import com.exoticworlds.core.fold.WorldFold;

public final class ContextOctaves {
    private final WorldFold fold;

    private final double scale;

    private final CompiledOctaves octaves;

    ContextOctaves(WorldFold fold, double scale, CompiledOctaves octaves) {
        this.fold = fold;
        this.scale = scale;
        this.octaves = octaves;
    }

    boolean isCompiledFor(WorldFold fold, double scale) {
        return this.scale == scale && this.fold.equals(fold);
    }

    float sample(double x, double y, double z) {
        return this.octaves.sample(x, y, z);
    }
}
