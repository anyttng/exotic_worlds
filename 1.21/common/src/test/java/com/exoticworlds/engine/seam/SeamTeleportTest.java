package com.exoticworlds.engine.seam;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import org.junit.jupiter.api.Test;

import com.exoticworlds.shape.flat.model.ShapeFixtures;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.fold.WorldFolds;

import net.minecraft.world.phys.Vec3;

class SeamTeleportTest {
    private static final int MIN_CHUNK = -16;
    private static final int MAX_CHUNK = 17;
    private static final double WIDTH_BLOCKS = (MAX_CHUNK - MIN_CHUNK) * 16.0;
    private static final WorldFold TORUS =
            WorldFolds.of(ShapeFixtures.torus(ShapeFixtures.loopedBounds(MIN_CHUNK, MAX_CHUNK, MIN_CHUNK, MAX_CHUNK)));

    @Test
    void anInBoundsDestinationComesBackAsTheSameInstance() {
        Vec3 destination = new Vec3(100.5, 64.0, -40.5);

        assertSame(destination, SeamTeleport.destination(TORUS, destination));
    }

    @Test
    void aDestinationPastTheSeamIsFolded() {
        Vec3 destination = new Vec3(300.5, 64.0, -40.5);

        assertEquals(new Vec3(300.5 - WIDTH_BLOCKS, 64.0, -40.5), SeamTeleport.destination(TORUS, destination));
    }
}
