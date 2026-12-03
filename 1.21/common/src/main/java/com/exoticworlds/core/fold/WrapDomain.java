package com.exoticworlds.core.fold;

import com.exoticworlds.core.ForeignSpan;
import java.util.List;

public class WrapDomain {
    private static final double LAP_COUNT_LIMIT = 0x1p63;

    public final int lowerBound;
    public final int upperBound;
    public final int domainLength;

    private final int seamRadius;
    private final int maxShiftLaps;

    private final List<ForeignSpan> foreignSpans;

    public WrapDomain(int lowerBound, int upperBound) {
        this(lowerBound, upperBound, List.of());
    }

    public WrapDomain(int lowerBound, int upperBound, List<ForeignSpan> foreignSpans) {
        this.lowerBound = lowerBound;
        this.upperBound = upperBound;
        this.domainLength = Math.abs(upperBound - lowerBound);
        this.seamRadius = this.domainLength / 2;
        this.maxShiftLaps = Integer.MAX_VALUE / Math.max(this.domainLength, 1);
        this.foreignSpans = List.copyOf(foreignSpans);
    }

    public boolean isForeign(int coord) {
        for (ForeignSpan span : foreignSpans) {
            if (span.contains(coord)) {
                return true;
            }
        }

        return false;
    }

    public boolean isForeign(double coord) {
        for (ForeignSpan span : foreignSpans) {
            if (span.contains(coord)) {
                return true;
            }
        }

        return false;
    }

    public boolean isMeetingForeign(double from, double to) {
        for (ForeignSpan span : foreignSpans) {
            if (span.isMeeting(from, to)) {
                return true;
            }
        }

        return false;
    }

    public int lapsOver(double coord) {
        if (!isOver(coord)) {
            return 0;
        }

        double quotient = lapQuotient(coord);
        if (!isCountingLaps(quotient)) {
            return 0;
        }

        long laps = (long) quotient;
        if (coord - (double) laps * domainLength < lowerBound) {
            laps--;
        }

        return Math.toIntExact(laps);
    }

    public int shiftOver(double coord) {
        return lapShift(lapsOver(coord));
    }

    public boolean canLap(double coord) {
        return !Double.isNaN(coord) && (!isOver(coord) || isCountingLaps(lapQuotient(coord)));
    }

    private double lapQuotient(double coord) {
        return Math.floor((coord - lowerBound) / domainLength);
    }

    private static boolean isCountingLaps(double quotient) {
        return quotient > Integer.MIN_VALUE && quotient <= Integer.MAX_VALUE;
    }

    public double wrap(double coord) {
        if (!isOver(coord)) {
            return coord;
        }

        int laps = lapsOver(coord);
        if (laps == 0) {
            return coord;
        }

        double wrapped = coord - (double) laps * domainLength;
        return wrapped >= upperBound ? lowerBound : wrapped;
    }

    public int wrap(int coord) {
        return isOver(coord) ? lowerBound + Math.floorMod(coord - lowerBound, domainLength) : coord;
    }

    public int wrapFrom(int anchor, int coord) {
        if (isForeign(anchor) || isForeign(coord)) {
            return coord;
        }

        return anchor + Math.floorMod(coord - anchor, domainLength);
    }

    public double unwrapAround(double refCoord, double coord) {
        double laps = lapsToward(refCoord, coord);
        return laps == 0.0 ? coord : coord - laps * domainLength;
    }

    public int unwrapAround(int refCoord, int coord) {
        long laps = lapsToward(refCoord, coord);
        return laps == 0 ? coord : (int) (coord - laps * domainLength);
    }

    public int shiftToward(double refCoord, double coord) {
        return lapShift((long) lapsToward(refCoord, coord));
    }

    public int shiftToward(int refCoord, int coord) {
        return lapShift(lapsToward(refCoord, coord));
    }

    private int lapShift(long laps) {
        if (laps == 0 || laps > maxShiftLaps || laps < -maxShiftLaps) {
            return 0;
        }

        return (int) (-laps * domainLength);
    }

    private double lapsToward(double refCoord, double coord) {
        double quotient = (coord - refCoord) / domainLength;
        if (!(Math.abs(quotient) < LAP_COUNT_LIMIT)) {
            return 0.0;
        }

        double laps = Math.round(quotient);
        if (laps == 0.0) {
            return 0.0;
        }

        if (isForeign(refCoord) || isForeign(coord)) {
            return 0.0;
        }

        if (quotient - laps == -0.5 && laps > 0) {
            return laps - 1;
        }

        return laps;
    }

    private long lapsToward(int refCoord, int coord) {
        long delta = (long) coord - refCoord;
        if (delta >= -seamRadius && delta <= seamRadius) {
            return 0;
        }

        if (isForeign(refCoord) || isForeign(coord)) {
            return 0;
        }

        long laps = Math.floorDiv(delta, domainLength);
        long doubledRemainder = 2 * (delta - laps * domainLength);
        if (doubledRemainder > domainLength || (doubledRemainder == domainLength && laps < 0)) {
            return laps + 1;
        }

        return laps;
    }

    public boolean isLooped() {
        return true;
    }

    public boolean isCopy(int coord, int copy) {
        if (coord == copy) {
            return true;
        }

        return !isForeign(coord) && !isForeign(copy) && Math.floorMod(copy - coord, domainLength) == 0;
    }

    public boolean isOver(double coord) {
        return (coord < lowerBound || coord >= upperBound) && !isForeign(coord);
    }

    public boolean isOver(int coord) {
        return (coord < lowerBound || coord >= upperBound) && !isForeign(coord);
    }

    public int overshoot(int coord) {
        if (!isOver(coord)) {
            return 0;
        }

        return coord >= upperBound ? coord - (upperBound - 1) : lowerBound - coord;
    }

    public boolean isSpanInside(double min, double max) {
        if (isForeign(min) && isForeign(max)) {
            return true;
        }

        return min >= lowerBound && min < upperBound && max <= upperBound;
    }

    public boolean canFitInHalf(double span) {
        return 2 * span <= domainLength;
    }

    public boolean isCoveringWorld(double span) {
        return span >= domainLength;
    }

    public boolean isFoldedOntoItself(int coordinateCount) {
        return coordinateCount > domainLength;
    }

    public int stepsToCoverTheWorld(int step) {
        if (step <= 0) {
            return Integer.MAX_VALUE;
        }

        int halfWorld = (domainLength + 1) / 2;
        return (halfWorld + step - 1) / step;
    }

    public boolean isOverlapping(int aMin, int aMax, int bMin, int bMax) {
        if (isForeign(aMin) || isForeign(aMax) || isForeign(bMin) || isForeign(bMax)) {
            return aMin <= bMax && bMin <= aMax;
        }

        long lowestShift = (long) aMin - bMax;
        long highestShift = (long) aMax - bMin;
        return Math.floorDiv(highestShift, domainLength) * (long) domainLength >= lowestShift;
    }

    public int[] laps(int regionMin, int regionMax) {
        return lapsBetween(lowerBound, upperBound - 1, regionMin, regionMax);
    }

    public int[] lapsBetween(int spanMin, int spanMax, int regionMin, int regionMax) {
        if (isForeign(spanMin) || isForeign(spanMax) || isForeign(regionMin) || isForeign(regionMax)) {
            return spanMin <= regionMax && regionMin <= spanMax ? new int[] {0, 0} : new int[] {0, -1};
        }

        return new int[] {
                Math.toIntExact(Math.ceilDiv((long) regionMin - spanMax, domainLength)),
                Math.toIntExact(Math.floorDiv((long) regionMax - spanMin, domainLength))};
    }

    public double scaleFrom(WrapDomain source, double declaredScale) {
        return source.scaleTo(this, declaredScale);
    }

    protected double scaleTo(WrapDomain destination, double declaredScale) {
        return (double) destination.domainLength / domainLength;
    }

    public List<double[]> spans(double min, double max) {
        if (isForeign(min) && isForeign(max)) {
            return List.of(new double[] {min, max});
        }

        double length = Math.min(max - min, domainLength);
        double start = wrap(min);
        double end = start + length;
        if (end <= upperBound) {
            return List.of(new double[] {start, end});
        }

        return List.of(
                new double[] {start, upperBound},
                new double[] {lowerBound, lowerBound + (end - upperBound)});
    }

    public List<int[]> cellSpans(int min, int max) {
        if (isForeign(min) && isForeign(max)) {
            return List.of(new int[] {min, max});
        }

        int length = (int) Math.min((long) max - min + 1, domainLength);
        int start = wrap(min);
        int end = start + length - 1;
        if (end < upperBound) {
            return List.of(new int[] {start, end});
        }

        return List.of(
                new int[] {start, upperBound - 1},
                new int[] {lowerBound, lowerBound + (end - upperBound)});
    }

    public static final class Noop extends WrapDomain {
        public Noop() {
            super(0, 0);
        }

        @Override
        public double wrap(double coord) {
            return coord;
        }

        @Override
        public int wrap(int coord) {
            return coord;
        }

        @Override
        public int wrapFrom(int anchor, int coord) {
            return coord;
        }

        @Override
        public double unwrapAround(double refCoord, double coord) {
            return coord;
        }

        @Override
        public int unwrapAround(int refCoord, int coord) {
            return coord;
        }

        @Override
        public int shiftToward(double refCoord, double coord) {
            return 0;
        }

        @Override
        public int shiftToward(int refCoord, int coord) {
            return 0;
        }

        @Override
        public boolean isLooped() {
            return false;
        }

        @Override
        public boolean isCopy(int coord, int copy) {
            return coord == copy;
        }

        @Override
        public boolean isOver(double coord) {
            return false;
        }

        @Override
        public boolean isOver(int coord) {
            return false;
        }

        @Override
        public int overshoot(int coord) {
            return 0;
        }

        @Override
        public boolean isSpanInside(double min, double max) {
            return true;
        }

        @Override
        public boolean canFitInHalf(double span) {
            return true;
        }

        @Override
        public boolean isCoveringWorld(double span) {
            return false;
        }

        @Override
        public boolean isFoldedOntoItself(int coordinateCount) {
            return false;
        }

        @Override
        public int stepsToCoverTheWorld(int step) {
            return Integer.MAX_VALUE;
        }

        @Override
        public double scaleFrom(WrapDomain source, double declaredScale) {
            return declaredScale;
        }

        @Override
        protected double scaleTo(WrapDomain destination, double declaredScale) {
            return declaredScale;
        }

        @Override
        public boolean isOverlapping(int aMin, int aMax, int bMin, int bMax) {
            return aMin <= bMax && bMin <= aMax;
        }

        @Override
        public int[] laps(int regionMin, int regionMax) {
            return new int[] {0, 0};
        }

        @Override
        public int[] lapsBetween(int spanMin, int spanMax, int regionMin, int regionMax) {
            return spanMin <= regionMax && regionMin <= spanMax ? new int[] {0, 0} : new int[] {0, -1};
        }

        @Override
        public List<double[]> spans(double min, double max) {
            return List.of(new double[] {min, max});
        }

        @Override
        public List<int[]> cellSpans(int min, int max) {
            return List.of(new int[] {min, max});
        }
    }
}
