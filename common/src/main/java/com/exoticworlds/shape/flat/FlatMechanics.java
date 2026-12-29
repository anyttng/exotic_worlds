package com.exoticworlds.shape.flat;

import java.util.Optional;

import com.exoticworlds.core.fold.PeriodicFold;
import com.exoticworlds.engine.mechanics.NoiseScaleSpan;
import com.exoticworlds.engine.mechanics.ShapeMechanics;
import com.exoticworlds.engine.mechanics.ShapeNoise;
import com.exoticworlds.shape.flat.noise.FlatNoise;
import com.exoticworlds.shape.flat.noise.LapScaleSpan;

public record FlatMechanics(PeriodicFold fold, ShapeNoise noise) implements ShapeMechanics {
    public FlatMechanics(PeriodicFold fold) {
        this(fold, new FlatNoise(fold));
    }

    @Override
    public ShapeNoise getNoise() {
        return this.noise;
    }

    @Override
    public Optional<NoiseScaleSpan> getNoiseScaleSpan() {
        return LapScaleSpan.of(this.fold);
    }
}
