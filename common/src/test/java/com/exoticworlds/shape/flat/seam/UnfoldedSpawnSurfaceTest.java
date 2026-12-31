package com.exoticworlds.shape.flat.seam;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.fold.WorldFolds;
import com.exoticworlds.shape.flat.model.ShapeFixtures;
import com.exoticworlds.core.world.SpawnPoint;
import com.exoticworlds.shape.flat.model.WorldLoopBounds;
import com.exoticworlds.engine.mechanics.ShapeMechanics;
import com.exoticworlds.engine.mechanics.SpawnSurface;
import com.exoticworlds.shape.StartupRegistrations;

import net.minecraft.core.BlockPos;

class UnfoldedSpawnSurfaceTest {
    private static final int WIDTH_CHUNKS = 32;
    private static final int PAST_THE_SEAM = 300;

    @BeforeAll
    static void registerShapes() {
        StartupRegistrations.options();
    }

    @Test
    void aTorusLeavesABlockPastTheSeamWhereItIs() {
        WorldFold torus = WorldFolds.of(ShapeFixtures.torus(WorldLoopBounds.ofWidth(WIDTH_CHUNKS)));
        SpawnSurface surface = ShapeMechanics.of(torus).getSpawnSurface();

        assertEquals(new BlockPos(PAST_THE_SEAM, 64, 5), surface.walked(new BlockPos(0, 64, 0), PAST_THE_SEAM, 5));
        assertEquals(new BlockPos(PAST_THE_SEAM, 0, 5), surface.nearestTo(SpawnPoint.DEFAULT, PAST_THE_SEAM, 5));
    }
}
