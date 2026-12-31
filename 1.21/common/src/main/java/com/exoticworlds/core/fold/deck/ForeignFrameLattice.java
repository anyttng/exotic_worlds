package com.exoticworlds.core.fold.deck;

import java.util.List;

import com.exoticworlds.core.ForeignFrame;
import com.exoticworlds.core.fold.ForeignFrameDomain;
import com.exoticworlds.core.fold.SeamTransform;
import com.exoticworlds.core.fold.WrapDomain;
import com.exoticworlds.core.world.FlatShape;

import net.minecraft.core.Direction;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;

final class ForeignFrameLattice extends DeckGroupLattice {
    ForeignFrameLattice(FlatShape shape, List<ForeignFrame> frames, int unit) {
        super(shape, unit,
                ForeignFrameDomain.of(domainOf(shape.bounds().x(), unit), frames, Direction.Axis.X, unit),
                ForeignFrameDomain.of(domainOf(shape.bounds().z(), unit), frames, Direction.Axis.Z, unit));
    }

    @Override
    DeckGroupLaps createLaps(WrapDomain x, WrapDomain z, Step[] steps) {
        return new ForeignFrameLaps(x, z, steps);
    }

    WrapDomain getAxis(Direction.Axis axis) {
        return switch (axis) {
            case X -> this.x;
            case Z -> this.z;
            case Y -> throw new IllegalArgumentException("The fold contract carries no Y axis");
        };
    }

    private boolean isForeign(double coordX, double coordZ) {
        return ForeignFrameDomain.isForeign(this.x, coordX) || ForeignFrameDomain.isForeign(this.z, coordZ);
    }

    private boolean isEitherForeign(double refX, double refZ, double targetX, double targetZ) {
        return isForeign(refX, refZ) || isForeign(targetX, targetZ);
    }

    private boolean isForeignBox(double minX, double maxX, double minZ, double maxZ) {
        return isForeignSpan(this.x, minX, maxX) || isForeignSpan(this.z, minZ, maxZ);
    }

    private static boolean isForeignSpan(WrapDomain domain, double min, double max) {
        return ForeignFrameDomain.isForeign(domain, min) && ForeignFrameDomain.isForeign(domain, max);
    }

    @Override
    boolean isOver(double coordX, double coordZ) {
        return super.isOver(coordX, coordZ) && !isForeign(coordX, coordZ);
    }

    @Override
    boolean isOver(int cellX, int cellZ) {
        return super.isOver(cellX, cellZ) && !isForeign(cellX, cellZ);
    }

    @Override
    int overshoot(int cellX, int cellZ) {
        return isForeign(cellX, cellZ) ? 0 : super.overshoot(cellX, cellZ);
    }

    @Override
    boolean isCrossingBounds(AABB box) {
        return super.isCrossingBounds(box) && !isForeignBox(box.minX, box.maxX, box.minZ, box.maxZ);
    }

    @Override
    boolean isCrossingBounds(BoundingBox region) {
        return super.isCrossingBounds(region)
                && !isForeignBox(region.minX(), region.maxX(), region.minZ(), region.maxZ());
    }

    @Override
    SeamTransform nearestMoveOfCell(int refX, int refZ, int targetX, int targetZ) {
        return isEitherForeign(refX, refZ, targetX, targetZ)
                ? SeamTransform.IDENTITY
                : super.nearestMoveOfCell(refX, refZ, targetX, targetZ);
    }

    @Override
    SeamTransform nearestMoveOfCoord(double refX, double refZ, double targetX, double targetZ) {
        return isEitherForeign(refX, refZ, targetX, targetZ)
                ? SeamTransform.IDENTITY
                : super.nearestMoveOfCoord(refX, refZ, targetX, targetZ);
    }

    @Override
    long nearestCellsSqrDistance(int refX, int refZ, int targetX, int targetZ) {
        return isEitherForeign(refX, refZ, targetX, targetZ)
                ? squared((long) targetX - refX) + squared((long) targetZ - refZ)
                : super.nearestCellsSqrDistance(refX, refZ, targetX, targetZ);
    }

    @Override
    double nearestCoordsSqrDistance(double refX, double refZ, double targetX, double targetZ) {
        return isEitherForeign(refX, refZ, targetX, targetZ)
                ? squared(targetX - refX) + squared(targetZ - refZ)
                : super.nearestCoordsSqrDistance(refX, refZ, targetX, targetZ);
    }
}
