package com.exoticworlds.compat.worldgen.terraforged;

import org.jspecify.annotations.Nullable;

import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.fold.WorldFolds;
import com.exoticworlds.engine.noise.GenerationFoldContext;
import com.exoticworlds.shape.flat.fold.PeriodicFold;

public final class RtfEntry {
    public static @Nullable WorldFold getGenerationFold() {
        WorldFold fold = getLapFold();
        return fold.isWrapped() ? fold : null;
    }

    public static WorldFold getLapFold() {
        return RtfLap.isActive() ? GenerationFoldContext.getContext().getFold() : WorldFolds.NOOP;
    }

    public static int foldX(WorldFold fold, int x, int z) {
        PeriodicFold periodic = PeriodicFold.of(fold);
        return periodic == null ? x : periodic.getBlockLattice().foldX(x, z);
    }

    public static float foldX(WorldFold fold, float x, float z) {
        PeriodicFold periodic = PeriodicFold.of(fold);
        return periodic == null ? x : (float) periodic.getBlockLattice().foldX((double) x, (double) z);
    }

    public static int foldZ(WorldFold fold, int z) {
        PeriodicFold periodic = PeriodicFold.of(fold);
        return periodic == null ? z : periodic.getBlockLattice().foldZ(z);
    }

    public static float foldZ(WorldFold fold, float z) {
        PeriodicFold periodic = PeriodicFold.of(fold);
        return periodic == null ? z : (float) periodic.getBlockLattice().foldZ((double) z);
    }

    private RtfEntry() {
    }
}
