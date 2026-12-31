package com.exoticworlds.engine.noise;

public interface AquiferCellGrid {
    int cellOriginX(int blockX, int blockZ);

    int cellOriginZ(int blockX, int blockZ);

    GenerationFoldContext.Context.DivisorScope divide(GenerationFoldContext.Context context);
}
