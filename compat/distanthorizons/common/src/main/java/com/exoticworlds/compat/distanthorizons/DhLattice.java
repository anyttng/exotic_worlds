package com.exoticworlds.compat.distanthorizons;

import org.jspecify.annotations.Nullable;

import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.shape.flat.fold.PeriodicFold;

public record DhLattice(PeriodicFold fold, int skewBlocks, String seamDistance) {
    public static @Nullable DhLattice of(WorldFold fold) {
        PeriodicFold periodic = PeriodicFold.of(fold);
        if (periodic == null) {
            return null;
        }

        int skewBlocks = periodic.getBlockLattice().getSkew();
        return new DhLattice(periodic, skewBlocks, DhSeamSql.seamDistance(periodic, skewBlocks));
    }
}
