package com.exoticworlds.compat.simpleclouds;

import com.exoticworlds.core.fold.WorldFold;

public record CloudShape(WorldFold shape, int skewBlocks) {
    public static CloudShape of(WorldFold fold) {
        return new CloudShape(fold, fold.getBlockLattice().getSkew());
    }
}
