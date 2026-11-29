package com.exoticworlds.engine.seam;

import com.exoticworlds.core.fold.TranslationLattice;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.fold.WrapDomain;
import com.exoticworlds.engine.fold.SeamDelta;

import net.minecraft.world.phys.Vec3;

record LatticeSpreadArea(TranslationLattice lattice, Bounds area) implements SpreadArea {
    static boolean isFittingInHalfTheWorld(WorldFold fold, Bounds area) {
        Vec3 diagonal = new Vec3(area.xSpanBlocks(), 0.0, area.zSpanBlocks());
        Vec3 antiDiagonal = new Vec3(area.xSpanBlocks(), 0.0, -area.zSpanBlocks());
        return SeamDelta.fold(fold, diagonal).equals(diagonal)
                && SeamDelta.fold(fold, antiDiagonal).equals(antiDiagonal);
    }

    @Override
    public Bounds getRandomBounds() {
        WrapDomain xAxis = this.lattice.getX();
        WrapDomain zAxis = this.lattice.getZ();
        boolean isXCovered = xAxis.isCoveringWorld(this.area.xSpanBlocks());
        boolean isZCovered = zAxis.isCoveringWorld(this.area.zSpanBlocks());
        return new Bounds(
                isXCovered ? xAxis.lowerBound : this.area.minX(),
                isZCovered ? zAxis.lowerBound : this.area.minZ(),
                isXCovered ? xAxis.upperBound : this.area.maxX(),
                isZCovered ? zAxis.upperBound : this.area.maxZ());
    }

    @Override
    public Confined confine(double x, double z) {
        boolean isXFree = this.lattice.getX().isCoveringWorld(this.area.xSpanBlocks());
        boolean isZFree = this.lattice.getZ().isCoveringWorld(this.area.zSpanBlocks());
        boolean isClamped = false;
        if (isZFree) {
            x -= (double) this.lattice.zLaps(z) * this.lattice.getSkew();
            z = this.lattice.foldZ(z);
        } else if (z < this.area.minZ()) {
            z = this.area.minZ();
            isClamped = true;
        } else if (z > this.area.maxZ()) {
            z = this.area.maxZ();
            isClamped = true;
        }

        if (isXFree) {
            x = this.lattice.getX().wrap(x);
        } else if (x < this.area.minX()) {
            x = this.area.minX();
            isClamped = true;
        } else if (x > this.area.maxX()) {
            x = this.area.maxX();
            isClamped = true;
        }

        return new Confined(x, z, isClamped);
    }
}
