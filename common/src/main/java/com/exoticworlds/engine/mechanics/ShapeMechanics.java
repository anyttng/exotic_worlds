package com.exoticworlds.engine.mechanics;

import com.exoticworlds.core.fold.WorldFold;

public interface ShapeMechanics {
    static ShapeMechanics of(WorldFold fold) {
        return fold.getSlot().getOrCreate(ShapeMechanics.class, fold, ShapeMechanicsRegistry::create);
    }

    ShapeNoise getNoise();
}
