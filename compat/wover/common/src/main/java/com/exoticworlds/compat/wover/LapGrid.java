package com.exoticworlds.compat.wover;

import com.exoticworlds.shape.flat.fold.TranslationLattice;
import com.exoticworlds.shape.flat.fold.WrapDomain;

import net.minecraft.core.Direction;

record LapGrid(LapAxis x, LapAxis z) {
    private static final double NO_SHRINK = 1.0;

    static LapGrid fit(TranslationLattice lattice, double xCellBlocks, double zCellBlocks, boolean areZCellsEven) {
        double shrink = Math.max(shrinkFor(lattice.getX(), xCellBlocks, false),
                shrinkFor(lattice.getZ(), zCellBlocks, areZCellsEven));
        return new LapGrid(LapAxis.of(lattice.getX(), xCellBlocks / shrink, false),
                LapAxis.of(lattice.getZ(), zCellBlocks / shrink, areZCellsEven));
    }

    LapAxis getAxis(Direction.Axis axis) {
        return axis == Direction.Axis.X ? this.x : this.z;
    }

    boolean isBounded() {
        return this.x.isLooped() && this.z.isLooped();
    }

    private static double shrinkFor(WrapDomain blocks, double cellBlocks, boolean areCellsEven) {
        return blocks.isLooped()
                ? Math.max(NO_SHRINK, cellBlocks * LapAxis.countOf(blocks, cellBlocks, areCellsEven) / blocks.domainLength)
                : NO_SHRINK;
    }
}
