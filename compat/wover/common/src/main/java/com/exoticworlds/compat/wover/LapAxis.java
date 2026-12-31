package com.exoticworlds.compat.wover;

import com.exoticworlds.compat.worldgen.LapCells;
import com.exoticworlds.compat.worldgen.OpenSimplexStandIn;
import com.exoticworlds.shape.flat.fold.WrapDomain;

record LapAxis(WrapDomain blocks, double cellBlocks, int cells) {
    private static final int MIN_LOOPED_CELLS = 2;

    private static final long MIN_CELLS = 1L;

    static LapAxis of(WrapDomain blocks, double cellBlocks, boolean areCellsEven) {
        return new LapAxis(blocks, cellBlocks, blocks.isLooped() ? countOf(blocks, cellBlocks, areCellsEven) : 0);
    }

    static int countOf(WrapDomain blocks, double cellBlocks, boolean areCellsEven) {
        int cells = Math.max(MIN_LOOPED_CELLS,
                Math.toIntExact(LapCells.whole(blocks.domainLength / cellBlocks, MIN_CELLS)));
        return areCellsEven && (cells & 1) == 1 ? cells + 1 : cells;
    }

    boolean isLooped() {
        return this.blocks.isLooped();
    }

    double toLattice(double block) {
        return isLooped()
                ? (this.blocks.fold(block) - this.blocks.lowerBound) * this.cells / this.blocks.domainLength
                : block / this.cellBlocks;
    }

    double period() {
        return isLooped() ? this.cells : OpenSimplexStandIn.UNBOUNDED;
    }

    double latticeBlocks() {
        return isLooped() ? (double) this.blocks.domainLength / this.cells : this.cellBlocks;
    }

    int wrapCell(int cell) {
        return isLooped() ? Math.floorMod(cell, this.cells) : cell;
    }
}
