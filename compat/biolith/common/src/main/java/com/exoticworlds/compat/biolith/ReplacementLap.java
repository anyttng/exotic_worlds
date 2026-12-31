package com.exoticworlds.compat.biolith;

import com.exoticworlds.compat.worldgen.LapCells;
import com.exoticworlds.shape.flat.fold.TranslationLattice;
import com.exoticworlds.shape.flat.fold.WrapDomain;
import com.exoticworlds.shape.flat.noise.LapFloor;
import com.exoticworlds.shape.flat.noise.PeriodicNoiseSampler;

record ReplacementLap(long xPeriod, long zPeriod, double shrink) {
    private static final long FLOOR_CELLS = LapFloor.TWO_CELLS.period;

    private static final double OPEN = 0.0;

    private static final double UNSHRUNK = 1.0;

    static ReplacementLap of(TranslationLattice lattice, double scale) {
        double xCells = cellsPerLap(lattice.getX(), scale);
        double zCells = cellsPerLap(lattice.getZ(), scale);
        double shrink = Math.max(shrinkOf(xCells), shrinkOf(zCells));
        return new ReplacementLap(periodOf(xCells, shrink), periodOf(zCells, shrink), shrink);
    }

    private static double cellsPerLap(WrapDomain domain, double scale) {
        return domain.isLooped() ? domain.domainLength * scale : OPEN;
    }

    private static double shrinkOf(double cells) {
        return cells == OPEN ? UNSHRUNK : LapCells.whole(cells, FLOOR_CELLS) / cells;
    }

    private static long periodOf(double cells, double shrink) {
        return cells == OPEN ? PeriodicNoiseSampler.UNBOUNDED_PERIOD : LapCells.whole(cells * shrink, FLOOR_CELLS);
    }
}
