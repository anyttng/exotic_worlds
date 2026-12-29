package com.exoticworlds.shape.cuboid.noise;

import com.exoticworlds.core.fold.cuboid.CuboidAtlas;
import com.exoticworlds.core.fold.cuboid.CuboidFace;
import com.exoticworlds.engine.mechanics.NoiseScaleSpan;
import com.exoticworlds.engine.noise.BoxDivisors;
import com.exoticworlds.engine.noise.cuboid.CuboidLattice;

import it.unimi.dsi.fastutil.ints.IntList;

public record CuboidScaleSpan(CuboidAtlas atlas, int rungBlocks) implements NoiseScaleSpan {
    public static CuboidScaleSpan of(CuboidAtlas atlas) {
        int shortest = Integer.MAX_VALUE;
        for (CuboidFace face : atlas.faces()) {
            shortest = Math.min(shortest, Math.min(face.widthBlocks(), face.depthBlocks()));
        }

        return new CuboidScaleSpan(atlas, shortest);
    }

    @Override
    public long rungCells(double layerScale) {
        return CuboidLattice.cellsAlong(this.rungBlocks, layerScale);
    }

    @Override
    public Object latticeCells(double layerScale) {
        return IntList.of(CuboidLattice.cells(this.atlas, layerScale, BoxDivisors.UNDIVIDED));
    }
}
