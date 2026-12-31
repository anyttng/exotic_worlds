package com.exoticworlds.shape.flat.noise;

import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.engine.noise.ClimateScaleCompression;
import com.exoticworlds.shape.flat.fold.PeriodicFold;
import com.exoticworlds.shape.flat.fold.TranslationLattice;
import com.exoticworlds.shape.flat.fold.WrapDomain;

import it.unimi.dsi.fastutil.doubles.DoubleList;

public final class LapCompression {
    private static final double HORIZONTAL_SHARE = 0.0;

    static final int UNBOUNDED_LAP = 0;

    public static boolean isCompressible(WorldFold fold, double verticalShare) {
        PeriodicFold periodic = PeriodicFold.of(fold);
        return verticalShare == HORIZONTAL_SHARE && periodic != null && lapBlocks(periodic) != UNBOUNDED_LAP;
    }

    public static double fitted(WorldFold fold, DoubleList amplitudes, double lowestFreqInputFactor,
            double baseScale) {
        int lap = lapBlocks(PeriodicFold.require(fold));
        return ClimateScaleCompression.fittedToCells(
                weightedCellsPerLap(amplitudes, lap * baseScale * lowestFreqInputFactor));
    }

    static int lapBlocks(PeriodicFold fold) {
        TranslationLattice lattice = fold.getBlockLattice();
        WrapDomain xDomain = lattice.getX();
        WrapDomain zDomain = lattice.getZ();
        if (xDomain.isLooped() && zDomain.isLooped()) {
            return Math.min(xDomain.domainLength, zDomain.domainLength);
        }

        if (xDomain.isLooped()) {
            return xDomain.domainLength;
        }

        return zDomain.isLooped() ? zDomain.domainLength : UNBOUNDED_LAP;
    }

    private static double weightedCellsPerLap(DoubleList amplitudes, double lowestOctaveCells) {
        double weighted = 0.0;
        double weight = 0.0;
        double cells = lowestOctaveCells;

        for (int i = 0; i < amplitudes.size(); i++) {
            double amplitude = amplitudes.getDouble(i);
            if (amplitude != 0.0) {
                double square = amplitude * amplitude;
                weighted += square * cells;
                weight += square;
            }

            cells *= 2.0;
        }

        return weight == 0.0 ? 0.0 : weighted / weight;
    }

    private LapCompression() {
    }
}
