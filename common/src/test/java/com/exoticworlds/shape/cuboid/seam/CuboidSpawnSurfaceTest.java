package com.exoticworlds.shape.cuboid.seam;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import com.exoticworlds.core.fold.WorldFolds;
import com.exoticworlds.core.world.SpawnPoint;
import com.exoticworlds.engine.mechanics.ShapeMechanics;
import com.exoticworlds.engine.mechanics.SpawnSurface;
import com.exoticworlds.shape.StartupRegistrations;
import com.exoticworlds.shape.cuboid.model.CuboidShape;

import net.minecraft.core.BlockPos;

class CuboidSpawnSurfaceTest {
    private static final CuboidShape CUBE = new CuboidShape(16, 16, 16);
    private static final BlockPos ON_TOP = new BlockPos(0, 64, -200);
    private static final SpawnPoint CHOSEN_ON_TOP = new SpawnPoint(0, -12);
    private static final int PAST_THE_EAST_EDGE_X = 150;
    private static final BlockPos ON_EAST = new BlockPos(199, 64, -106);

    @BeforeAll
    static void registerShapes() {
        StartupRegistrations.options();
    }

    private static SpawnSurface surface() {
        return ShapeMechanics.of(WorldFolds.of(CUBE)).getSpawnSurface();
    }

    @Test
    void aStepOverTheTurnedEdgeOfTheTopLandsOnTheEastFace() {
        assertEquals(ON_EAST, surface().walked(ON_TOP, PAST_THE_EAST_EDGE_X, ON_TOP.getZ()));
    }

    @Test
    void aBlockOnTheEastFaceIsMeasuredOverTheEdgeFromAPointOnTheTop() {
        BlockPos nearest = surface().nearestTo(CHOSEN_ON_TOP, ON_EAST.getX(), ON_EAST.getZ());

        assertEquals(new BlockPos(PAST_THE_EAST_EDGE_X, 0, ON_TOP.getZ()), nearest);
    }
}
