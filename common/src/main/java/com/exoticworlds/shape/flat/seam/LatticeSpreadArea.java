package com.exoticworlds.shape.flat.seam;

import java.util.Optional;

import com.exoticworlds.engine.fold.SeamDelta;
import com.exoticworlds.engine.seam.SpreadArea;
import com.exoticworlds.shape.flat.fold.PeriodicFold;
import com.exoticworlds.shape.flat.fold.TranslationLattice;
import com.exoticworlds.shape.flat.fold.WrapDomain;

import net.minecraft.world.phys.Vec3;

public record LatticeSpreadArea(TranslationLattice lattice, Bounds area) implements SpreadArea {
    public static Optional<SpreadArea> of(PeriodicFold fold, Bounds area) {
        return isFittingInHalfTheWorld(fold, area)
                ? Optional.empty()
                : Optional.of(new LatticeSpreadArea(fold.getBlockLattice(), area));
    }

    private static boolean isFittingInHalfTheWorld(PeriodicFold fold, Bounds area) {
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
            x = this.lattice.getX().fold(x);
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
