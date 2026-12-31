package com.exoticworlds.shape.flat.fold;

import java.util.List;

import com.exoticworlds.core.ForeignFrame;
import com.exoticworlds.core.ForeignSpan;

import net.minecraft.core.Direction;

public final class ForeignFrameDomain extends WrapDomain {
    private final List<ForeignSpan> spans;

    public ForeignFrameDomain(int lowerBound, int upperBound, List<ForeignSpan> spans) {
        super(lowerBound, upperBound);
        this.spans = List.copyOf(spans);
    }

    public static WrapDomain of(WrapDomain bare, List<ForeignFrame> frames, Direction.Axis axis, int unit) {
        return bare.isLooped()
                ? new ForeignFrameDomain(bare.lowerBound, bare.upperBound,
                        frames.stream().map(frame -> frame.getChunks(axis).scaled(unit)).toList())
                : bare;
    }

    public static boolean isForeign(WrapDomain domain, double coord) {
        return domain instanceof ForeignFrameDomain framed && framed.isForeign(coord);
    }

    public static boolean isMeetingForeign(WrapDomain domain, double from, double to) {
        return domain instanceof ForeignFrameDomain framed && framed.isMeetingForeign(from, to);
    }

    public boolean isForeign(double coord) {
        for (ForeignSpan span : this.spans) {
            if (span.contains(coord)) {
                return true;
            }
        }

        return false;
    }

    private boolean isMeetingForeign(double from, double to) {
        for (ForeignSpan span : this.spans) {
            if (span.isMeeting(from, to)) {
                return true;
            }
        }

        return false;
    }

    private boolean isEitherForeign(double first, double second) {
        return isForeign(first) || isForeign(second);
    }

    @Override
    public boolean isOver(double coord) {
        return super.isOver(coord) && !isForeign(coord);
    }

    @Override
    public boolean isOver(int coord) {
        return super.isOver(coord) && !isForeign(coord);
    }

    @Override
    public int overshoot(int coord) {
        return isForeign(coord) ? 0 : super.overshoot(coord);
    }

    @Override
    public double nearestCopy(double refCoord, double coord) {
        double nearest = super.nearestCopy(refCoord, coord);
        return nearest == coord || isEitherForeign(refCoord, coord) ? coord : nearest;
    }

    @Override
    public int nearestCopy(int refCoord, int coord) {
        int nearest = super.nearestCopy(refCoord, coord);
        return nearest == coord || isEitherForeign(refCoord, coord) ? coord : nearest;
    }

    @Override
    public int shiftToward(double refCoord, double coord) {
        int shift = super.shiftToward(refCoord, coord);
        return shift == 0 || isEitherForeign(refCoord, coord) ? 0 : shift;
    }

    @Override
    public int shiftToward(int refCoord, int coord) {
        int shift = super.shiftToward(refCoord, coord);
        return shift == 0 || isEitherForeign(refCoord, coord) ? 0 : shift;
    }

    @Override
    public boolean isCopy(int coord, int copy) {
        return coord == copy || (!isEitherForeign(coord, copy) && super.isCopy(coord, copy));
    }

    @Override
    public boolean isSpanInside(double min, double max) {
        return (isForeign(min) && isForeign(max)) || super.isSpanInside(min, max);
    }

    @Override
    public boolean isOverlapping(int aMin, int aMax, int bMin, int bMax) {
        return (isEitherForeign(aMin, aMax) || isEitherForeign(bMin, bMax))
                ? aMin <= bMax && bMin <= aMax
                : super.isOverlapping(aMin, aMax, bMin, bMax);
    }

    @Override
    public int[] lapsBetween(int spanMin, int spanMax, int regionMin, int regionMax) {
        if (isEitherForeign(spanMin, spanMax) || isEitherForeign(regionMin, regionMax)) {
            return spanMin <= regionMax && regionMin <= spanMax ? new int[] {0, 0} : new int[] {0, -1};
        }

        return super.lapsBetween(spanMin, spanMax, regionMin, regionMax);
    }

    @Override
    public int[] lapsInReach(int ref, int nearest, int reach) {
        return isForeign(nearest) ? new int[] {0} : super.lapsInReach(ref, nearest, reach);
    }

    @Override
    public List<double[]> spans(double min, double max) {
        return isForeign(min) && isForeign(max) ? List.of(new double[] {min, max}) : super.spans(min, max);
    }

    @Override
    public List<int[]> cellSpans(int min, int max) {
        return isForeign(min) && isForeign(max) ? List.of(new int[] {min, max}) : super.cellSpans(min, max);
    }
}
