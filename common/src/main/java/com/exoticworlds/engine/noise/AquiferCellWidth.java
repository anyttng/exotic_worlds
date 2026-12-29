package com.exoticworlds.engine.noise;

import com.exoticworlds.core.world.Divisors;

public final class AquiferCellWidth {
    private static final int SMALLEST_CELL_COUNT = 1;

    public static int closestDividing(int widthBlocks, int vanillaCellWidthBlocks) {
        double vanillaCellCount = (double) widthBlocks / vanillaCellWidthBlocks;
        int cellCount = SMALLEST_CELL_COUNT;

        for (int divisor : Divisors.of(widthBlocks)) {
            cellCount = nearer(cellCount, divisor, vanillaCellCount);
        }

        return widthBlocks / cellCount;
    }

    private static int nearer(int chosen, int candidate, double vanillaCellCount) {
        double chosenDistance = Math.abs(chosen - vanillaCellCount);
        double candidateDistance = Math.abs(candidate - vanillaCellCount);
        if (candidateDistance < chosenDistance) {
            return candidate;
        }

        return candidateDistance > chosenDistance ? chosen : Math.max(chosen, candidate);
    }

    private AquiferCellWidth() {
    }
}
