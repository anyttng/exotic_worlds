package com.exoticworlds.shape.cuboid;

import com.exoticworlds.core.fold.cuboid.CuboidFold;
import com.exoticworlds.engine.mechanics.ShapeMechanics;
import com.exoticworlds.engine.mechanics.ShapeNoise;
import com.exoticworlds.shape.cuboid.noise.CuboidNoise;

public record CuboidMechanics(CuboidFold fold, ShapeNoise noise) implements ShapeMechanics {
    public CuboidMechanics(CuboidFold fold) {
        this(fold, new CuboidNoise(fold));
    }

    @Override
    public ShapeNoise getNoise() {
        return this.noise;
    }
}
