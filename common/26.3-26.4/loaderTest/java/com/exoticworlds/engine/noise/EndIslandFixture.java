package com.exoticworlds.engine.noise;

import java.util.Random;

import com.exoticworlds.shape.flat.model.ShapeFixtures;
import com.exoticworlds.shape.flat.model.WorldLoopBounds;
import com.exoticworlds.shape.flat.model.WorldLoopBounds.AxisBounds;
import com.exoticworlds.shape.flat.fold.PeriodicFold;
import com.exoticworlds.shape.flat.fold.PeriodicFolds;
import com.exoticworlds.shape.flat.fold.WrapDomain;

import net.minecraft.world.level.levelgen.densityfunction.DensityFunction;
import net.minecraft.world.level.levelgen.densityfunction.DensityFunctions;

public final class EndIslandFixture {
    private static final int SWEEP_REACH_BLOCKS = 13 * 16;
    private static final int UNBOUNDED_SPAN_BLOCKS = 4096;
    private static final float NO_ISLAND_HEIGHT = -100.0F;

    public static final PeriodicFold TORUS = PeriodicFolds.of(
            ShapeFixtures.torus(ShapeFixtures.loopedBounds(-128, 128, -96, 96)));

    public static final PeriodicFold CYLINDER = PeriodicFolds.of(ShapeFixtures.cylinder(
            new WorldLoopBounds(new AxisBounds.Looped(-128, 128), AxisBounds.Unbounded.INSTANCE)));

    public static final DensityFunction END_ISLANDS = DensityFunctions.endOuterIslands();

    public static final double NO_ISLAND_DENSITY = EndIslandHeights.density(NO_ISLAND_HEIGHT);

    public static int acrossTheSeam(Random random, WrapDomain domain) {
        return domain.lowerBound - SWEEP_REACH_BLOCKS + random.nextInt(2 * SWEEP_REACH_BLOCKS);
    }

    public static int anyBlock(Random random, WrapDomain domain) {
        if (!domain.isLooped()) {
            return random.nextInt(UNBOUNDED_SPAN_BLOCKS) - UNBOUNDED_SPAN_BLOCKS / 2;
        }

        return domain.lowerBound + random.nextInt(domain.domainLength);
    }

    private EndIslandFixture() {
    }
}
