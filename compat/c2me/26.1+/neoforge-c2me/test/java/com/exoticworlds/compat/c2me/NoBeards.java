package com.exoticworlds.compat.c2me;

import net.minecraft.world.level.levelgen.Beardifier;
import net.minecraft.world.level.levelgen.DensityFunctions;

final class NoBeards {
    static final DensityFunctions.BeardifierOrMarker NONE = Beardifier.EMPTY;

    private NoBeards() {
    }
}
