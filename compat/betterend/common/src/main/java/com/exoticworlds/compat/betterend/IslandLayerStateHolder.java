package com.exoticworlds.compat.betterend;

public interface IslandLayerStateHolder {
    IslandLayerState exotic_worlds$saveState();

    void exotic_worlds$restoreState(IslandLayerState state);
}
