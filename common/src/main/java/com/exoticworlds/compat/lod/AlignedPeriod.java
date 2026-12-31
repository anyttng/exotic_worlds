package com.exoticworlds.compat.lod;

import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.shape.flat.fold.PeriodicFold;

import net.minecraft.core.Direction;

public record AlignedPeriod(long xBlocks, long zBlocks, long xShiftBlocks) {
    private static final long NO_PERIOD = 0L;
    private static final int INVERSE_NEWTON_STEPS = 5;

    public static AlignedPeriod of(WorldFold fold, int skewBlocks, int alignExponent) {
        PeriodicFold periodic = PeriodicFold.of(fold);
        if (periodic == null) {
            return new AlignedPeriod(NO_PERIOD, NO_PERIOD, 0L);
        }

        long x = periodic.isLooped(Direction.Axis.X)
                ? blocks(periodic.getWidthBlocks(Direction.Axis.X), alignExponent)
                : NO_PERIOD;
        if (!periodic.isLooped(Direction.Axis.Z)) {
            return new AlignedPeriod(x, NO_PERIOD, 0L);
        }

        int widthZ = periodic.getWidthBlocks(Direction.Axis.Z);
        int lapsExponent = alignExponent - Math.min(alignExponent, Integer.numberOfTrailingZeros(widthZ));
        if (skewBlocks == 0) {
            return new AlignedPeriod(x, ((long) widthZ) << lapsExponent, 0L);
        }

        int widthX = periodic.getWidthBlocks(Direction.Axis.X);
        int alignX = Math.min(alignExponent, Integer.numberOfTrailingZeros(widthX));
        lapsExponent = Math.max(lapsExponent, alignX - Integer.numberOfTrailingZeros(skewBlocks));
        long rowShiftBlocks = ((long) skewBlocks) << lapsExponent;
        return new AlignedPeriod(x, ((long) widthZ) << lapsExponent, shift(widthX, alignExponent, rowShiftBlocks, x));
    }

    public static long blocks(int worldWidthBlocks, int alignExponent) {
        int gcd = 1 << Math.min(Integer.numberOfTrailingZeros(worldWidthBlocks), alignExponent);
        return (long) (worldWidthBlocks / gcd) << alignExponent;
    }

    public long foldX(WorldFold fold, long blockX, long blockZ) {
        PeriodicFold periodic = PeriodicFold.of(fold);
        if (periodic == null) {
            return blockX;
        }

        long x = blockX;
        if (xShiftBlocks != 0L) {
            x -= Math.floorDiv(blockZ - periodic.getMinBlock(Direction.Axis.Z), zBlocks) * xShiftBlocks;
        }

        if (periodic.isLooped(Direction.Axis.X)) {
            x -= Math.floorDiv(x - periodic.getMinBlock(Direction.Axis.X), xBlocks) * xBlocks;
        }

        return x;
    }

    public long foldZ(WorldFold fold, long blockZ) {
        PeriodicFold periodic = PeriodicFold.of(fold);
        if (periodic == null || !periodic.isLooped(Direction.Axis.Z)) {
            return blockZ;
        }

        return blockZ - Math.floorDiv(blockZ - periodic.getMinBlock(Direction.Axis.Z), zBlocks) * zBlocks;
    }

    public int laps(WorldFold fold, Direction.Axis axis) {
        PeriodicFold periodic = PeriodicFold.of(fold);
        if (periodic == null || !periodic.isLooped(axis)) {
            return 1;
        }

        return (int) ((axis == Direction.Axis.X ? xBlocks : zBlocks) / periodic.getWidthBlocks(axis));
    }

    private static long shift(int widthX, int alignExponent, long rowShiftBlocks, long periodX) {
        int alignX = Integer.numberOfTrailingZeros(widthX);
        if (alignX >= alignExponent) {
            return Math.floorMod(rowShiftBlocks, periodX);
        }

        long oddWidth = widthX >> alignX;
        long mask = (1L << (alignExponent - alignX)) - 1;
        long laps = (-(rowShiftBlocks >> alignX) * inverseOfOdd(oddWidth)) & mask;
        return Math.floorMod(rowShiftBlocks + laps * widthX, periodX);
    }

    private static long inverseOfOdd(long odd) {
        long inverse = odd;
        for (int step = 0; step < INVERSE_NEWTON_STEPS; step++) {
            inverse *= 2 - odd * inverse;
        }

        return inverse;
    }
}
