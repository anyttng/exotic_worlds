package com.exoticworlds.compat.wover;

import com.exoticworlds.core.fold.WorldFold;

public final class SquareLapMap<T> extends LapMap<T> {
    static final double SITE_SIZES = 1.44;

    private static final boolean ARE_ROWS_SHIFTED = false;

    private static final double JITTER = 0.15;

    private static final double WARP_CELLS = 0.3;

    private static final double SUB_RATIO = 2.0;

    private static final double SUB_ODDS = 1.0;

    private static final int SUB_DRAWS = 1;

    private static final Style STYLE = new Style(ARE_ROWS_SHIFTED, JITTER, WARP_CELLS, SUB_RATIO, SUB_ODDS,
            SUB_DRAWS);

    public SquareLapMap(WorldFold fold, int sizeXZ, double factor, long seed, LapPicker<T> picker) {
        super(fold, factor, siteGrid(fold, sizeXZ / factor), STYLE, seed, picker);
    }

    static double siteBlocks(double sizeXZ) {
        return sizeXZ * SITE_SIZES;
    }

    private static LapGrid siteGrid(WorldFold fold, double sizeXZ) {
        double site = siteBlocks(sizeXZ);
        return LapGrid.fit(fold.getBlockLattice(), site, site, false);
    }
}
