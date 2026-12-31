package com.exoticworlds.shape.flat.fold;

final class ForeignFrameLaps extends DeckGroupLaps {
    private final WrapDomain x;

    private final WrapDomain z;

    ForeignFrameLaps(WrapDomain x, WrapDomain z, DeckGroupLattice.Step[] steps) {
        super(x, z, steps);
        this.x = x;
        this.z = z;
    }

    private boolean isForeign(double coordX, double coordZ) {
        return ForeignFrameDomain.isForeign(this.x, coordX) || ForeignFrameDomain.isForeign(this.z, coordZ);
    }

    @Override
    boolean isUnmoved(int cellX, int cellZ) {
        return super.isUnmoved(cellX, cellZ) || isForeign(cellX, cellZ);
    }

    @Override
    long ofCoords(double coordX, double coordZ) {
        return isForeign(coordX, coordZ) ? NONE : super.ofCoords(coordX, coordZ);
    }
}
