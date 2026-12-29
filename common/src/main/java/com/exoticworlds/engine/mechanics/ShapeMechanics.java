package com.exoticworlds.engine.mechanics;

import java.util.Optional;

import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.engine.noise.AquiferCellGrid;

public interface ShapeMechanics {
    static ShapeMechanics of(WorldFold fold) {
        return fold.getSlot().getOrCreate(ShapeMechanics.class, fold, ShapeMechanicsRegistry::create);
    }

    ShapeNoise getNoise();

    Optional<NoiseScaleSpan> getNoiseScaleSpan();

    AquiferCellGrid createAquiferCellGrid(int vanillaCellWidthBlocks);
}
