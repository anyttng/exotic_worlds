package com.exoticworlds.compat.wover;

import com.exoticworlds.compat.worldgen.LapLattice;
import com.exoticworlds.core.fold.WorldFold;

public final class HexLapMap<T> extends LapMap<T> {
    static final double SITE_CELLS = 9.55;

    static final double ROW_HEIGHT = Math.sqrt(3.0) / 2.0;

    private static final boolean ARE_ROWS_SHIFTED = true;

    private static final double JITTER = 0.5;

    private static final double WARP_RATE = 0.5;

    private static final double WARP_CELLS = 0.6;

    private static final double SUB_RATIO = 3.8;

    private static final double SUB_ODDS = 0.69;

    private static final int SUB_DRAWS = 2;

    private static final Style STYLE = new Style(ARE_ROWS_SHIFTED, JITTER, WARP_CELLS, WARP_RATE, SUB_RATIO,
            SUB_ODDS, SUB_DRAWS);

    public HexLapMap(WorldFold fold, float scale, double factor, int seed, LapPicker<T> picker) {
        super(fold, factor, siteGrid(fold, scale / factor), STYLE, seed, picker);
    }

    static double siteBlocks(double scale) {
        return scale * SITE_CELLS;
    }

    private static LapGrid siteGrid(WorldFold fold, double scale) {
        double site = siteBlocks(scale);
        return LapGrid.fit(LapLattice.ofBlocks(fold), site, site * ROW_HEIGHT, true);
    }
}
