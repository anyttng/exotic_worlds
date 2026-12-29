package com.exoticworlds.shape.cuboid;

import java.util.Optional;

import com.exoticworlds.core.fold.cuboid.CuboidFold;
import com.exoticworlds.engine.mechanics.NoiseScaleSpan;
import com.exoticworlds.engine.mechanics.ShapeMechanics;
import com.exoticworlds.engine.mechanics.ShapeNoise;
import com.exoticworlds.shape.cuboid.noise.CuboidNoise;
import com.exoticworlds.shape.cuboid.noise.CuboidScaleSpan;

public record CuboidMechanics(CuboidFold fold, ShapeNoise noise) implements ShapeMechanics {
    public CuboidMechanics(CuboidFold fold) {
        this(fold, new CuboidNoise(fold));
    }

    @Override
    public ShapeNoise getNoise() {
        return this.noise;
    }

    @Override
    public Optional<NoiseScaleSpan> getNoiseScaleSpan() {
        return Optional.of(CuboidScaleSpan.of(this.fold.getCuboidAtlas()));
    }
}
