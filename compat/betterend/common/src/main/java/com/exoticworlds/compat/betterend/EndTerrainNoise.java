package com.exoticworlds.compat.betterend;

import com.exoticworlds.compat.worldgen.OpenSimplexStandIn;

import net.minecraft.core.Direction;

public final class EndTerrainNoise {
    private static final double BLOCK = 1.0;

    public static double samplePlane(OpenSimplexStandIn noise, EndTerrainLap lap, double x, double z, double xScale,
            double zScale, double unitBlocks) {
        return noise.eval(frameX(lap, x, z, xScale, zScale), z, lap.period(Direction.Axis.X, unitBlocks) * xScale,
                lap.period(Direction.Axis.Z, unitBlocks) * zScale);
    }

    public static double sampleVolume(OpenSimplexStandIn noise, EndTerrainLap lap, double x, double y, double z,
            double xScale, double zScale) {
        return noise.eval(frameX(lap, x, z, xScale, zScale), y, z, lap.period(Direction.Axis.X, BLOCK) * xScale,
                lap.period(Direction.Axis.Z, BLOCK) * zScale);
    }

    private static double frameX(EndTerrainLap lap, double x, double z, double xScale, double zScale) {
        return lap.isSheared() ? lap.frameX(x / xScale, z / zScale) * xScale : x;
    }

    private EndTerrainNoise() {
    }
}
