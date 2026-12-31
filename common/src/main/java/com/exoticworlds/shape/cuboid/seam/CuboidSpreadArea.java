package com.exoticworlds.shape.cuboid.seam;

import java.util.Optional;

import com.exoticworlds.engine.seam.SpreadArea;
import com.exoticworlds.shape.cuboid.fold.CuboidFold;

import net.minecraft.core.Direction;

public record CuboidSpreadArea(Bounds area) implements SpreadArea {
    public static Optional<SpreadArea> of(CuboidFold fold, Bounds area) {
        return isFittingInHalfTheWorld(fold, area)
                ? Optional.empty()
                : Optional.of(new CuboidSpreadArea(area));
    }

    private static boolean isFittingInHalfTheWorld(CuboidFold fold, Bounds area) {
        return fold.canFitInHalfBlocks(Direction.Axis.X, area.xSpanBlocks())
                && fold.canFitInHalfBlocks(Direction.Axis.Z, area.zSpanBlocks());
    }

    @Override
    public Bounds getRandomBounds() {
        return this.area;
    }

    @Override
    public Confined confine(double x, double z) {
        double confinedX = Math.clamp(x, this.area.minX(), this.area.maxX());
        double confinedZ = Math.clamp(z, this.area.minZ(), this.area.maxZ());
        return new Confined(confinedX, confinedZ, confinedX != x || confinedZ != z);
    }
}
