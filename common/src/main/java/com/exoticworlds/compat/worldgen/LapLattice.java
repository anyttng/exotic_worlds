package com.exoticworlds.compat.worldgen;

import com.exoticworlds.core.fold.PeriodicFold;
import com.exoticworlds.core.fold.TranslationLattice;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.fold.WrapDomain;

public final class LapLattice {
    private static final TranslationLattice OPEN =
            TranslationLattice.unskewed(new WrapDomain.Noop(), new WrapDomain.Noop());

    public static TranslationLattice ofBlocks(WorldFold fold) {
        PeriodicFold periodic = PeriodicFold.of(fold);
        return periodic == null ? OPEN : periodic.getBlockLattice();
    }

    private LapLattice() {
    }
}
