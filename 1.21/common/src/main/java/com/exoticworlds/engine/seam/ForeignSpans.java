package com.exoticworlds.engine.seam;

import com.exoticworlds.core.fold.WorldFold;

import net.minecraft.core.Direction;

public final class ForeignSpans {
    public static boolean isForeign(WorldFold fold, Direction.Axis axis, double blockCoord) {
        return fold.isForeignBlock(axis, blockCoord);
    }

    private ForeignSpans() {
    }
}
