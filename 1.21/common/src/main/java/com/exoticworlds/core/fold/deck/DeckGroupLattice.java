package com.exoticworlds.core.fold.deck;

import java.util.ArrayList;
import java.util.List;

import org.jspecify.annotations.Nullable;

import com.exoticworlds.core.ForeignSpan;
import com.exoticworlds.core.fold.SeamBoxes;
import com.exoticworlds.core.fold.SeamTransform;
import com.exoticworlds.core.fold.TranslationLattice;
import com.exoticworlds.core.fold.WrapDomain;
import com.exoticworlds.core.world.FlatShape;
import com.exoticworlds.core.world.WorldLoopBounds.AxisBounds;

import net.minecraft.core.Direction;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;

final class DeckGroupLattice {
    private static final int CANDIDATE_REACH = 2;

    record Step(SeamTransform generator, boolean isOnX) {
        Step {
            if (generator.isSwappingAxes()) {
                throw new IllegalArgumentException("A deck group step folds one axis, got the turned " + generator);
            }
        }
    }

    final WrapDomain x;

    final WrapDomain z;

    private final Step[] steps;

    private final SeamTransform[] candidates;

    final @Nullable TranslationLattice translations;

    final DeckGroupRegions regions;

    final DeckGroupLaps laps;

    DeckGroupLattice(FlatShape shape, List<ForeignSpan> xSpans, List<ForeignSpan> zSpans, int unit) {
        this.x = domainOf(shape.bounds().x(), xSpans, unit);
        this.z = domainOf(shape.bounds().z(), zSpans, unit);

        int skew = shape.skewChunks() * unit;
        this.steps = orderSteps(stepAlongX(shape, unit), stepAlongZ(shape, unit, skew),
                isMirrored(shape.mirror(), Direction.Axis.Z));
        this.candidates = buildCandidates(this.steps);
        this.laps = new DeckGroupLaps(this.x, this.z, this.steps);
        this.translations = shape.mirror() == null ? new TranslationLattice(this.x, this.z, skew) : null;
        this.regions = new DeckGroupRegions(this.x, this.z, this.steps);
    }

    private @Nullable Step stepAlongX(FlatShape shape, int unit) {
        if (!(shape.bounds().x() instanceof AxisBounds.Looped)) {
            return null;
        }

        SeamTransform generator = isMirrored(shape.mirror(), Direction.Axis.Z)
                ? SeamTransform.glideX(this.x.domainLength, mirrorShift(mirrorLine(shape.mirror(), unit), this.z))
                : SeamTransform.translation(this.x.domainLength, 0);
        return new Step(generator, true);
    }

    private @Nullable Step stepAlongZ(FlatShape shape, int unit, int skew) {
        if (!(shape.bounds().z() instanceof AxisBounds.Looped)) {
            return null;
        }

        SeamTransform generator = isMirrored(shape.mirror(), Direction.Axis.X)
                ? SeamTransform.glideZ(mirrorShift(mirrorLine(shape.mirror(), unit), this.x), this.z.domainLength)
                : SeamTransform.translation(skew, this.z.domainLength);
        return new Step(generator, false);
    }

    private static boolean isMirrored(FlatShape.@Nullable Mirror mirror, Direction.Axis axis) {
        return mirror != null && mirror.axis() == axis;
    }

    private static int mirrorLine(FlatShape.@Nullable Mirror mirror, int unit) {
        return mirror == null ? 0 : mirror.lineChunk() * unit;
    }

    private static int mirrorShift(int mirrorLine, WrapDomain mirrored) {
        int rawShift = 2 * mirrorLine;
        if (mirrored instanceof WrapDomain.Noop) {
            return rawShift;
        }

        int anchor = mirrored.lowerBound + mirrored.upperBound;
        int offset = Math.floorMod(rawShift - anchor, mirrored.domainLength);
        return anchor + (2 * offset > mirrored.domainLength ? offset - mirrored.domainLength : offset);
    }

    private static WrapDomain domainOf(AxisBounds axis, List<ForeignSpan> spans, int unit) {
        return switch (axis) {
            case AxisBounds.Looped looped -> new WrapDomain(looped.minChunk() * unit, looped.maxChunk() * unit, spans);
            case AxisBounds.Unbounded() -> new WrapDomain.Noop();
        };
    }

    private static Step[] orderSteps(@Nullable Step xStep, @Nullable Step zStep, boolean isZMirrored) {
        if (xStep == null && zStep == null) {
            return new Step[0];
        }

        if (xStep == null) {
            return new Step[] {zStep};
        }

        if (zStep == null) {
            return new Step[] {xStep};
        }

        return isZMirrored ? new Step[] {xStep, zStep} : new Step[] {zStep, xStep};
    }

    private static SeamTransform[] buildCandidates(Step[] steps) {
        if (steps.length == 0) {
            return new SeamTransform[] {SeamTransform.IDENTITY};
        }

        List<SeamTransform> built = new ArrayList<>();
        for (int first = -CANDIDATE_REACH; first <= CANDIDATE_REACH; first++) {
            SeamTransform firstPower = steps[0].generator().power(first);
            if (steps.length == 1) {
                built.add(firstPower);
                continue;
            }

            for (int second = -CANDIDATE_REACH; second <= CANDIDATE_REACH; second++) {
                built.add(firstPower.then(steps[1].generator().power(second)));
            }
        }

        return built.toArray(new SeamTransform[0]);
    }

    private int candidateCount() {
        return this.translations == null ? this.candidates.length : this.translations.getNearCount();
    }

    private long nearFirst(double deltaX, double deltaZ) {
        return this.translations == null ? 0L : this.translations.nearFirst(deltaX, deltaZ);
    }

    private long nearSecond(double deltaX, double deltaZ) {
        return this.translations == null ? 0L : this.translations.nearSecond(deltaX, deltaZ);
    }

    private int candidateSignX(int index) {
        return this.translations == null ? this.candidates[index].xSign() : 1;
    }

    private int candidateSignZ(int index) {
        return this.translations == null ? this.candidates[index].zSign() : 1;
    }

    private int candidateOffsetX(int index, long first, long second) {
        return this.translations == null ? this.candidates[index].xShift() : candidateShiftX(this.translations, index, first, second);
    }

    private int candidateOffsetZ(int index, long first, long second) {
        return this.translations == null ? this.candidates[index].zShift() : candidateShiftZ(this.translations, index, first, second);
    }

    private static int candidateShiftX(TranslationLattice translations, int index, long first, long second) {
        return Math.toIntExact(-translations.nearShiftX(first, second, index));
    }

    private static int candidateShiftZ(TranslationLattice translations, int index, long first, long second) {
        return Math.toIntExact(-translations.nearShiftZ(first, second, index));
    }

    private int candidateCellX(int index, long first, long second, int x, int z) {
        return this.translations == null
                ? this.candidates[index].applyCellX(x, z)
                : x + candidateShiftX(this.translations, index, first, second);
    }

    private int candidateCellZ(int index, long first, long second, int x, int z) {
        return this.translations == null
                ? this.candidates[index].applyCellZ(x, z)
                : z + candidateShiftZ(this.translations, index, first, second);
    }

    private double candidateX(int index, long first, long second, double x, double z) {
        return this.translations == null
                ? this.candidates[index].applyX(x, z)
                : x + candidateShiftX(this.translations, index, first, second);
    }

    private double candidateZ(int index, long first, long second, double x, double z) {
        return this.translations == null
                ? this.candidates[index].applyZ(x, z)
                : z + candidateShiftZ(this.translations, index, first, second);
    }

    SeamTransform foldMoveOfCell(int cellX, int cellZ) {
        return this.laps.transformOf(this.laps.ofCells(cellX, cellZ));
    }

    SeamTransform foldMoveOfCoord(double coordX, double coordZ) {
        return this.laps.transformOf(this.laps.ofCoords(coordX, coordZ));
    }

    private SeamTransform nearestTransform(long toTarget, int index, long first, long second, long toRef) {
        int signX = this.laps.signThroughX(toTarget, candidateSignX(index), toRef);
        int signZ = this.laps.signThroughZ(toTarget, candidateSignZ(index), toRef);
        int shiftX = this.laps.shiftThroughX(toTarget, candidateSignX(index), candidateOffsetX(index, first, second),
                toRef);
        int shiftZ = this.laps.shiftThroughZ(toTarget, candidateSignZ(index), candidateOffsetZ(index, first, second),
                toRef);
        return signX > 0 && signZ > 0 && shiftX == 0 && shiftZ == 0
                ? SeamTransform.IDENTITY
                : new SeamTransform(signX, signZ, shiftX, shiftZ);
    }

    SeamTransform between(int fromX, int fromZ, int toX, int toZ) {
        return foldMoveOfCell(fromX, fromZ).then(foldMoveOfCell(toX, toZ).inverse());
    }

    boolean isOver(double coordX, double coordZ) {
        return !this.laps.isForeign(coordX, coordZ) && (this.x.isOver(coordX) || this.z.isOver(coordZ));
    }

    boolean isOver(int cellX, int cellZ) {
        return !this.laps.isForeign(cellX, cellZ) && (this.x.isOver(cellX) || this.z.isOver(cellZ));
    }

    int overshoot(int cellX, int cellZ) {
        return this.laps.isForeign(cellX, cellZ) ? 0 : Math.max(this.x.overshoot(cellX), this.z.overshoot(cellZ));
    }

    boolean isCrossingBounds(AABB box) {
        return !isForeignBox(box.minX, box.maxX, box.minZ, box.maxZ) && SeamBoxes.isCrossing(this.x, this.z, box);
    }

    boolean isCrossingBounds(BoundingBox region) {
        return !isForeignBox(region.minX(), region.maxX(), region.minZ(), region.maxZ())
                && SeamBoxes.isCrossing(this.x, this.z, region);
    }

    private boolean isForeignBox(double minX, double maxX, double minZ, double maxZ) {
        return (this.x.isForeign(minX) && this.x.isForeign(maxX))
                || (this.z.isForeign(minZ) && this.z.isForeign(maxZ));
    }

    private boolean isEitherForeign(double refX, double refZ, double targetX, double targetZ) {
        return this.laps.isForeign(refX, refZ) || this.laps.isForeign(targetX, targetZ);
    }

    SeamTransform nearestMoveOfCell(int refX, int refZ, int targetX, int targetZ) {
        if (isEitherForeign(refX, refZ, targetX, targetZ)) {
            return SeamTransform.IDENTITY;
        }

        long toRef = this.laps.ofCells(refX, refZ);
        long toTarget = this.laps.ofCells(targetX, targetZ);
        int foldedTargetX = this.laps.foldCellX(toTarget, targetX);
        int foldedTargetZ = this.laps.foldCellZ(toTarget, targetZ);

        int deltaX = foldedTargetX - this.laps.foldCellX(toRef, refX);
        int deltaZ = foldedTargetZ - this.laps.foldCellZ(toRef, refZ);
        long first = nearFirst(deltaX, deltaZ);
        long second = nearSecond(deltaX, deltaZ);
        int bestIndex = nearestCellCandidate(refX, refZ, targetX, targetZ, toRef, first, second,
                foldedTargetX, foldedTargetZ);
        return bestIndex < 0
                ? SeamTransform.IDENTITY
                : nearestTransform(toTarget, bestIndex, first, second, toRef);
    }

    long nearestCellsSqrDistance(int refX, int refZ, int targetX, int targetZ) {
        if (isEitherForeign(refX, refZ, targetX, targetZ)) {
            return squared((long) targetX - refX) + squared((long) targetZ - refZ);
        }

        long toRef = this.laps.ofCells(refX, refZ);
        long toTarget = this.laps.ofCells(targetX, targetZ);
        int foldedTargetX = this.laps.foldCellX(toTarget, targetX);
        int foldedTargetZ = this.laps.foldCellZ(toTarget, targetZ);

        int deltaX = foldedTargetX - this.laps.foldCellX(toRef, refX);
        int deltaZ = foldedTargetZ - this.laps.foldCellZ(toRef, refZ);
        long first = nearFirst(deltaX, deltaZ);
        long second = nearSecond(deltaX, deltaZ);
        int bestIndex = nearestCellCandidate(refX, refZ, targetX, targetZ, toRef, first, second,
                foldedTargetX, foldedTargetZ);
        if (bestIndex < 0) {
            return squared((long) targetX - refX) + squared((long) targetZ - refZ);
        }

        long copyX = this.laps.unfoldCellX(toRef,
                candidateCellX(bestIndex, first, second, foldedTargetX, foldedTargetZ));
        long copyZ = this.laps.unfoldCellZ(toRef,
                candidateCellZ(bestIndex, first, second, foldedTargetX, foldedTargetZ));
        return squared(copyX - refX) + squared(copyZ - refZ);
    }

    private int nearestCellCandidate(int refX, int refZ, int targetX, int targetZ, long toRef,
            long first, long second, int foldedTargetX, int foldedTargetZ) {
        int bestIndex = -1;
        long bestSqrDistance = squared((long) targetX - refX) + squared((long) targetZ - refZ);
        long bestShiftX = 0;
        long bestShiftZ = 0;
        for (int index = 0; index < candidateCount(); index++) {
            int inFrameX = candidateCellX(index, first, second, foldedTargetX, foldedTargetZ);
            int inFrameZ = candidateCellZ(index, first, second, foldedTargetX, foldedTargetZ);
            long copyX = this.laps.unfoldCellX(toRef, inFrameX);
            long copyZ = this.laps.unfoldCellZ(toRef, inFrameZ);
            long sqrDistance = squared(copyX - refX) + squared(copyZ - refZ);
            long shiftX = copyX - targetX;
            long shiftZ = copyZ - targetZ;
            if (sqrDistance < bestSqrDistance || (sqrDistance == bestSqrDistance
                    && isCloserToRest(shiftX, shiftZ, bestShiftX, bestShiftZ))) {
                bestIndex = index;
                bestSqrDistance = sqrDistance;
                bestShiftX = shiftX;
                bestShiftZ = shiftZ;
            }
        }

        return bestIndex;
    }

    SeamTransform nearestMoveOfCoord(double refX, double refZ, double targetX, double targetZ) {
        if (isEitherForeign(refX, refZ, targetX, targetZ)) {
            return SeamTransform.IDENTITY;
        }

        long toRef = this.laps.ofCoords(refX, refZ);
        long toTarget = this.laps.ofCoords(targetX, targetZ);
        double foldedTargetX = this.laps.foldX(toTarget, targetX);
        double foldedTargetZ = this.laps.foldZ(toTarget, targetZ);

        double deltaX = foldedTargetX - this.laps.foldX(toRef, refX);
        double deltaZ = foldedTargetZ - this.laps.foldZ(toRef, refZ);
        if (!isWithinShiftReach(deltaX, deltaZ)) {
            return SeamTransform.IDENTITY;
        }

        long first = nearFirst(deltaX, deltaZ);
        long second = nearSecond(deltaX, deltaZ);
        int bestIndex = nearestCoordCandidate(refX, refZ, targetX, targetZ, toRef, first, second,
                foldedTargetX, foldedTargetZ);
        return bestIndex < 0
                ? SeamTransform.IDENTITY
                : nearestTransform(toTarget, bestIndex, first, second, toRef);
    }

    double nearestCoordsSqrDistance(double refX, double refZ, double targetX, double targetZ) {
        if (isEitherForeign(refX, refZ, targetX, targetZ)) {
            return squared(targetX - refX) + squared(targetZ - refZ);
        }

        long toRef = this.laps.ofCoords(refX, refZ);
        long toTarget = this.laps.ofCoords(targetX, targetZ);
        double foldedTargetX = this.laps.foldX(toTarget, targetX);
        double foldedTargetZ = this.laps.foldZ(toTarget, targetZ);

        double deltaX = foldedTargetX - this.laps.foldX(toRef, refX);
        double deltaZ = foldedTargetZ - this.laps.foldZ(toRef, refZ);
        if (!isWithinShiftReach(deltaX, deltaZ)) {
            return squared(targetX - refX) + squared(targetZ - refZ);
        }

        long first = nearFirst(deltaX, deltaZ);
        long second = nearSecond(deltaX, deltaZ);
        int bestIndex = nearestCoordCandidate(refX, refZ, targetX, targetZ, toRef, first, second,
                foldedTargetX, foldedTargetZ);
        if (bestIndex < 0) {
            return squared(targetX - refX) + squared(targetZ - refZ);
        }

        double copyX = this.laps.unfoldX(toRef, candidateX(bestIndex, first, second, foldedTargetX, foldedTargetZ));
        double copyZ = this.laps.unfoldZ(toRef, candidateZ(bestIndex, first, second, foldedTargetX, foldedTargetZ));
        return squared(copyX - refX) + squared(copyZ - refZ);
    }

    private boolean isWithinShiftReach(double deltaX, double deltaZ) {
        return (!this.x.isLooped() || Math.abs(deltaX) <= DeckGroupLaps.SHIFT_REACH)
                && (!this.z.isLooped() || Math.abs(deltaZ) <= DeckGroupLaps.SHIFT_REACH);
    }

    private int nearestCoordCandidate(double refX, double refZ, double targetX, double targetZ, long toRef,
            long first, long second, double foldedTargetX, double foldedTargetZ) {
        int bestIndex = -1;
        double bestSqrDistance = squared(targetX - refX) + squared(targetZ - refZ);
        double bestShiftX = 0.0;
        double bestShiftZ = 0.0;
        for (int index = 0; index < candidateCount(); index++) {
            double inFrameX = candidateX(index, first, second, foldedTargetX, foldedTargetZ);
            double inFrameZ = candidateZ(index, first, second, foldedTargetX, foldedTargetZ);
            double copyX = this.laps.unfoldX(toRef, inFrameX);
            double copyZ = this.laps.unfoldZ(toRef, inFrameZ);
            double sqrDistance = squared(copyX - refX) + squared(copyZ - refZ);
            double shiftX = copyX - targetX;
            double shiftZ = copyZ - targetZ;
            if (sqrDistance < bestSqrDistance || (sqrDistance == bestSqrDistance
                    && isCloserToRest(shiftX, shiftZ, bestShiftX, bestShiftZ))) {
                bestIndex = index;
                bestSqrDistance = sqrDistance;
                bestShiftX = shiftX;
                bestShiftZ = shiftZ;
            }
        }

        return bestIndex;
    }

    private static boolean isCloserToRest(long firstX, long firstZ, long secondX, long secondZ) {
        long first = squared(firstX) + squared(firstZ);
        long second = squared(secondX) + squared(secondZ);
        if (first != second) {
            return first < second;
        }

        return firstX != secondX ? firstX < secondX : firstZ < secondZ;
    }

    private static boolean isCloserToRest(double firstX, double firstZ, double secondX, double secondZ) {
        double first = squared(firstX) + squared(firstZ);
        double second = squared(secondX) + squared(secondZ);
        if (first != second) {
            return first < second;
        }

        return firstX != secondX ? firstX < secondX : firstZ < secondZ;
    }

    private static long squared(long value) {
        return value * value;
    }

    private static double squared(double value) {
        return value * value;
    }
}
