package com.exoticworlds.compat.simpleclouds;

import com.exoticworlds.compat.worldgen.LapLattice;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.shape.flat.fold.TranslationLattice;

public record CloudShape(WorldFold shape, TranslationLattice lattice) {
    public static CloudShape of(WorldFold fold) {
        return new CloudShape(fold, LapLattice.ofBlocks(fold));
    }
}
