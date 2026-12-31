package com.exoticworlds.shape.flat.noise;

import com.exoticworlds.engine.noise.AquiferCellGrid;
import com.exoticworlds.engine.noise.AquiferCellWidth;
import com.exoticworlds.engine.noise.GenerationFoldContext;
import com.exoticworlds.shape.flat.fold.TranslationLattice;
import com.exoticworlds.shape.flat.fold.WrapDomain;

public record TilingCellGrid(int xCellWidthBlocks, int zCellWidthBlocks, int skewBlocks, int rowsPerLap,
        AxisDivisors divisors)
        implements AquiferCellGrid {
    private static final int UNOFFSET_ROWS = 1;

    public static TilingCellGrid of(TranslationLattice lattice, int vanillaCellWidthBlocks) {
        int xCellWidthBlocks = tilingWidthBlocks(lattice.getX(), vanillaCellWidthBlocks);
        int zCellWidthBlocks = tilingWidthBlocks(lattice.getZ(), vanillaCellWidthBlocks);
        int rowsPerLap = lattice.isSkewed() ? lattice.getZ().domainLength / zCellWidthBlocks : UNOFFSET_ROWS;
        return new TilingCellGrid(xCellWidthBlocks, zCellWidthBlocks, lattice.getSkew(), rowsPerLap,
                new AxisDivisors(xCellWidthBlocks, zCellWidthBlocks));
    }

    @Override
    public int cellOriginX(int blockX, int blockZ) {
        if (this.skewBlocks == TranslationLattice.NO_SKEW) {
            return Math.floorDiv(blockX, this.xCellWidthBlocks) * this.xCellWidthBlocks;
        }

        int rowOffsetBlocks = (int) Math.floorDiv((long) Math.floorDiv(blockZ, this.zCellWidthBlocks) * this.skewBlocks, this.rowsPerLap);
        return Math.floorDiv(blockX - rowOffsetBlocks, this.xCellWidthBlocks) * this.xCellWidthBlocks + rowOffsetBlocks;
    }

    public int cellOriginZ(int blockZ) {
        return Math.floorDiv(blockZ, this.zCellWidthBlocks) * this.zCellWidthBlocks;
    }

    @Override
    public int cellOriginZ(int blockX, int blockZ) {
        return cellOriginZ(blockZ);
    }

    @Override
    public GenerationFoldContext.Context.DivisorScope divide(GenerationFoldContext.Context context) {
        return context.withDivisors(this.divisors);
    }

    private static int tilingWidthBlocks(WrapDomain domain, int vanillaCellWidthBlocks) {
        return domain.isLooped()
                ? AquiferCellWidth.closestDividing(domain.domainLength, vanillaCellWidthBlocks)
                : vanillaCellWidthBlocks;
    }
}
