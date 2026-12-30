package com.exoticworlds.shape.cuboid.noise;

import com.exoticworlds.core.fold.cuboid.CuboidFold;
import com.exoticworlds.engine.mechanics.ShapeNoise;

public record CuboidNoise(CuboidFold fold) implements ShapeNoise {
}
