package com.exoticworlds.engine.seam;

import org.jspecify.annotations.Nullable;

import com.exoticworlds.core.fold.WorldFold;

public sealed interface SpreadArea permits LatticeSpreadArea, CuboidSpreadArea {
    record Bounds(double minX, double minZ, double maxX, double maxZ) {
        double xSpanBlocks() {
            return this.maxX - this.minX;
        }

        double zSpanBlocks() {
            return this.maxZ - this.minZ;
        }
    }

    record Confined(double x, double z, boolean isClamped) {
    }

    static @Nullable SpreadArea of(WorldFold fold, Bounds area) {
        if (fold.getCuboidAtlas() == null) {
            return LatticeSpreadArea.isFittingInHalfTheWorld(fold, area)
                    ? null
                    : new LatticeSpreadArea(fold.getBlockLattice(), area);
        }

        return CuboidSpreadArea.isFittingInHalfTheWorld(fold, area) ? null : new CuboidSpreadArea(area);
    }

    Bounds getRandomBounds();

    Confined confine(double x, double z);
}
