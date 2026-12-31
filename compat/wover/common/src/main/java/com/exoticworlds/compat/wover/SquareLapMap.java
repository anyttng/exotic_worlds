package com.exoticworlds.compat.wover;

import com.exoticworlds.compat.worldgen.LapLattice;
import com.exoticworlds.core.fold.WorldFold;

public final class SquareLapMap<T> extends LapMap<T> {
    static final double SITE_SIZES = 2.21;

    private static final boolean ARE_ROWS_SHIFTED = false;

    private static final double JITTER = 0.15;

    private static final double WARP_RATE = 1.5;

    private static final double WARP_CELLS = 0.5;

    private static final double SUB_RATIO = 1.2;

    private static final double SUB_ODDS = 1.0;

    private static final int SUB_DRAWS = 1;

    private static final Style STYLE = new Style(ARE_ROWS_SHIFTED, JITTER, WARP_CELLS, WARP_RATE, SUB_RATIO,
            SUB_ODDS, SUB_DRAWS);

    public SquareLapMap(WorldFold fold, int sizeXZ, double factor, long seed, LapPicker<T> picker) {
        super(fold, factor, siteGrid(fold, sizeXZ / factor), STYLE, seed, picker);
    }

    static double siteBlocks(double sizeXZ) {
        return sizeXZ * SITE_SIZES;
    }

    private static LapGrid siteGrid(WorldFold fold, double sizeXZ) {
        double site = siteBlocks(sizeXZ);
        return LapGrid.fit(LapLattice.ofBlocks(fold), site, site, false);
    }
}
