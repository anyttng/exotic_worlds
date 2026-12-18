package com.exoticworlds.compat.betterend;

import org.betterx.betterend.noise.OpenSimplexNoise;

import com.exoticworlds.compat.worldgen.LapNoise;
import com.exoticworlds.compat.worldgen.StandInHolder;
import com.exoticworlds.core.fold.WorldFold;

public final class BetterEndSurfaceNoise {
    public static double eval(OpenSimplexNoise noise, WorldFold fold, double x, double z, double xScale,
            double zScale) {
        return LapNoise.eval(((StandInHolder) (Object) noise).exotic_worlds$getStandIn(), fold, x, z, xScale, zScale);
    }

    private BetterEndSurfaceNoise() {
    }
}
