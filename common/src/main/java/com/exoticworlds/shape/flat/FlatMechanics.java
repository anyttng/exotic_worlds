package com.exoticworlds.shape.flat;

import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.engine.mechanics.ShapeMechanics;
import com.exoticworlds.engine.mechanics.ShapeNoise;
import com.exoticworlds.shape.flat.noise.FlatNoise;

public record FlatMechanics(WorldFold fold, ShapeNoise noise) implements ShapeMechanics {
    public FlatMechanics(WorldFold fold) {
        this(fold, new FlatNoise(fold));
    }

    @Override
    public ShapeNoise getNoise() {
        return this.noise;
    }
}
