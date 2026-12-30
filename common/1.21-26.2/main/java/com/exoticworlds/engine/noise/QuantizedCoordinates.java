package com.exoticworlds.engine.noise;

import net.minecraft.world.level.levelgen.DensityFunction;

public final class QuantizedCoordinates {
    public static DensityFunction.FunctionContext inBlocks(AquiferCellGrid grid, int blockX, int cellY, int blockZ) {
        return new DensityFunction.SinglePointContext(
                grid.cellOriginX(blockX, blockZ), cellY, grid.cellOriginZ(blockX, blockZ));
    }

    private QuantizedCoordinates() {
    }
}
