package com.exoticworlds.core.fold.deck;

import com.exoticworlds.core.fold.SeamTransform;
import com.exoticworlds.core.fold.WrapDomain;

final class DeckGroupLaps {
    static final long NONE = 0L;

    static final int SHIFT_REACH = Integer.MAX_VALUE / 8;

    private static final int COORD_FOLD_ATTEMPTS = 3;

    private final WrapDomain x;

    private final WrapDomain z;

    private final DeckGroupLattice.Step[] steps;

    private final int[] lapReach;

    DeckGroupLaps(WrapDomain x, WrapDomain z, DeckGroupLattice.Step[] steps) {
        this.x = x;
        this.z = z;
        this.steps = steps;
        this.lapReach = new int[steps.length];
        for (int index = 0; index < steps.length; index++) {
            this.lapReach[index] = SHIFT_REACH / widestShift(steps[index].generator());
        }
    }

    private static int widestShift(SeamTransform generator) {
        int isAlongX = generator.xSign() > 0 ? Math.abs(generator.xShift()) : 0;
        int alongZ = generator.zSign() > 0 ? Math.abs(generator.zShift()) : 0;
        return Math.max(Math.max(isAlongX, alongZ), 1);
    }

    boolean isForeign(double coordX, double coordZ) {
        return this.x.isForeign(coordX) || this.z.isForeign(coordZ);
    }

    boolean isUnmoved(int cellX, int cellZ) {
        return (!this.x.isOver(cellX) && !this.z.isOver(cellZ)) || isForeign(cellX, cellZ);
    }

    long ofCells(int cellX, int cellZ) {
        if (isUnmoved(cellX, cellZ)) {
            return NONE;
        }

        int currentX = cellX;
        int currentZ = cellZ;
        int first = 0;
        int second = 0;
        for (int index = 0; index < this.steps.length; index++) {
            int exponent = stepExponent(index, currentX, currentZ);
            if (exponent == 0) {
                continue;
            }

            SeamTransform generator = this.steps[index].generator();
            currentX = generator.powerApplyCellX(exponent, currentX);
            currentZ = generator.powerApplyCellZ(exponent, currentZ);
            if (index == 0) {
                first = exponent;
            } else {
                second = exponent;
            }
        }

        return pack(first, second);
    }

    long foldCells(int cellX, int cellZ) {
        int currentX = cellX;
        int currentZ = cellZ;
        for (int index = 0; index < this.steps.length; index++) {
            int exponent = stepExponent(index, currentX, currentZ);
            if (exponent != 0) {
                SeamTransform generator = this.steps[index].generator();
                currentX = generator.powerApplyCellX(exponent, currentX);
                currentZ = generator.powerApplyCellZ(exponent, currentZ);
            }
        }

        return packCells(currentX, currentZ);
    }

    static int cellX(long cells) {
        return (int) cells;
    }

    static int cellZ(long cells) {
        return (int) (cells >> Integer.SIZE);
    }

    private static long packCells(int cellX, int cellZ) {
        return ((long) cellZ << Integer.SIZE) | Integer.toUnsignedLong(cellX);
    }

    private int stepExponent(int index, int currentX, int currentZ) {
        DeckGroupLattice.Step step = this.steps[index];
        WrapDomain domain = step.isOnX() ? this.x : this.z;
        int coord = step.isOnX() ? currentX : currentZ;
        if (coord >= domain.lowerBound && coord < domain.upperBound) {
            return 0;
        }

        return Math.toIntExact(-Math.floorDiv((long) coord - domain.lowerBound, domain.domainLength));
    }

    long ofCoords(double coordX, double coordZ) {
        if (isForeign(coordX, coordZ)) {
            return NONE;
        }

        double currentX = coordX;
        double currentZ = coordZ;
        int first = 0;
        int second = 0;
        for (int index = 0; index < this.steps.length; index++) {
            DeckGroupLattice.Step step = this.steps[index];
            WrapDomain domain = step.isOnX() ? this.x : this.z;
            int exponent = 0;
            for (int attempt = 0; attempt < COORD_FOLD_ATTEMPTS; attempt++) {
                double coord = step.isOnX() ? currentX : currentZ;
                double laps = Math.floor((coord - domain.lowerBound) / domain.domainLength);
                if (laps == 0.0 || !(Math.abs(laps) <= this.lapReach[index])) {
                    break;
                }

                int move = (int) -laps;
                double movedX = step.generator().powerApplyX(move, currentX);
                double movedZ = step.generator().powerApplyZ(move, currentZ);
                currentX = movedX;
                currentZ = movedZ;
                exponent = Math.addExact(exponent, move);
            }

            if (index == 0) {
                first = exponent;
            } else {
                second = exponent;
            }
        }

        return pack(first, second);
    }

    private static long pack(int first, int second) {
        return ((long) first << Integer.SIZE) | Integer.toUnsignedLong(second);
    }

    private static int first(long laps) {
        return (int) (laps >> Integer.SIZE);
    }

    private static int second(long laps) {
        return (int) laps;
    }

    double foldX(long laps, double x) {
        return signX(laps) * x + shiftX(laps);
    }

    double foldZ(long laps, double z) {
        return signZ(laps) * z + shiftZ(laps);
    }

    int foldCellX(long laps, int x) {
        return SeamTransform.cellOf(signX(laps), shiftX(laps), x);
    }

    int foldCellZ(long laps, int z) {
        return SeamTransform.cellOf(signZ(laps), shiftZ(laps), z);
    }

    double unfoldX(long laps, double x) {
        int sign = signX(laps);
        return sign * x + -sign * shiftX(laps);
    }

    double unfoldZ(long laps, double z) {
        int sign = signZ(laps);
        return sign * z + -sign * shiftZ(laps);
    }

    int unfoldCellX(long laps, int x) {
        int sign = signX(laps);
        return SeamTransform.cellOf(sign, -sign * shiftX(laps), x);
    }

    int unfoldCellZ(long laps, int z) {
        int sign = signZ(laps);
        return SeamTransform.cellOf(sign, -sign * shiftZ(laps), z);
    }

    SeamTransform transformOf(long laps) {
        return laps == NONE
                ? SeamTransform.IDENTITY
                : new SeamTransform(signX(laps), signZ(laps), shiftX(laps), shiftZ(laps));
    }

    int signThroughX(long toTarget, int candidateSign, long toRef) {
        return signX(toTarget) * candidateSign * signX(toRef);
    }

    int signThroughZ(long toTarget, int candidateSign, long toRef) {
        return signZ(toTarget) * candidateSign * signZ(toRef);
    }

    int shiftThroughX(long toTarget, int candidateSign, int candidateShift, long toRef) {
        int refSign = signX(toRef);
        return refSign * (candidateSign * shiftX(toTarget) + candidateShift) + -refSign * shiftX(toRef);
    }

    int shiftThroughZ(long toTarget, int candidateSign, int candidateShift, long toRef) {
        int refSign = signZ(toRef);
        return refSign * (candidateSign * shiftZ(toTarget) + candidateShift) + -refSign * shiftZ(toRef);
    }

    private int signX(long laps) {
        return stepSignX(0, first(laps)) * stepSignX(1, second(laps));
    }

    private int signZ(long laps) {
        return stepSignZ(0, first(laps)) * stepSignZ(1, second(laps));
    }

    private int shiftX(long laps) {
        return stepSignX(1, second(laps)) * stepShiftX(0, first(laps)) + stepShiftX(1, second(laps));
    }

    private int shiftZ(long laps) {
        return stepSignZ(1, second(laps)) * stepShiftZ(0, first(laps)) + stepShiftZ(1, second(laps));
    }

    private int stepSignX(int index, int exponent) {
        return exponent == 0 ? 1 : this.steps[index].generator().powerSignX(exponent);
    }

    private int stepSignZ(int index, int exponent) {
        return exponent == 0 ? 1 : this.steps[index].generator().powerSignZ(exponent);
    }

    private int stepShiftX(int index, int exponent) {
        return exponent == 0 ? 0 : this.steps[index].generator().powerShiftX(exponent);
    }

    private int stepShiftZ(int index, int exponent) {
        return exponent == 0 ? 0 : this.steps[index].generator().powerShiftZ(exponent);
    }
}
