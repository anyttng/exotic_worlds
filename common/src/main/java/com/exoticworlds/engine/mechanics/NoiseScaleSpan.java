package com.exoticworlds.engine.mechanics;

public interface NoiseScaleSpan {
    int rungBlocks();

    long rungCells(double layerScale);

    Object latticeCells(double layerScale);
}
