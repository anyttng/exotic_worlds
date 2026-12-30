package com.exoticworlds.core.gen;

import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.NoiseRouter;

public final class RouterReads {
    public static DensityFunction getSurfaceEstimate(NoiseRouter router) {
        return router.initialDensityWithoutJaggedness();
    }

    private RouterReads() {
    }
}
