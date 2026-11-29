package com.exoticworlds.engine.seam;

import com.exoticworlds.core.fold.WorldFold;

import net.minecraft.core.Direction;

record CuboidSpreadArea(Bounds area) implements SpreadArea {
    static boolean isFittingInHalfTheWorld(WorldFold fold, Bounds area) {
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
