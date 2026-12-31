package com.exoticworlds.engine.seam;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.Set;

import org.junit.jupiter.api.Test;

import com.exoticworlds.shape.flat.model.ShapeFixtures;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.fold.WorldFolds;

import net.minecraft.world.entity.PositionMoveRotation;
import net.minecraft.world.entity.Relative;
import net.minecraft.world.phys.Vec3;

class SeamTeleportTest {
    private static final int MIN_CHUNK = -16;
    private static final int MAX_CHUNK = 17;
    private static final double WIDTH_BLOCKS = (MAX_CHUNK - MIN_CHUNK) * 16.0;
    private static final WorldFold TORUS =
            WorldFolds.of(ShapeFixtures.torus(ShapeFixtures.loopedBounds(MIN_CHUNK, MAX_CHUNK, MIN_CHUNK, MAX_CHUNK)));

    @Test
    void anInBoundsDestinationComesBackAsTheSameInstance() {
        PositionMoveRotation destination = destinationAt(new Vec3(100.5, 64.0, -40.5));

        assertSame(destination, SeamTeleport.destination(TORUS, Vec3.ZERO, destination, Set.of()));
        assertSame(destination, SeamTeleport.destination(TORUS, Vec3.ZERO, destination, Relative.ALL));
    }

    @Test
    void anAbsoluteDestinationPastTheSeamIsFolded() {
        PositionMoveRotation destination = destinationAt(new Vec3(300.5, 64.0, -40.5));

        PositionMoveRotation folded = SeamTeleport.destination(TORUS, Vec3.ZERO, destination, Set.of());

        assertEquals(new Vec3(300.5 - WIDTH_BLOCKS, 64.0, -40.5), folded.position());
        assertEquals(destination.deltaMovement(), folded.deltaMovement());
        assertEquals(destination.yRot(), folded.yRot());
    }

    @Test
    void aRelativeOffsetFromAnAnchorPastTheSeamTakesTheLap() {
        PositionMoveRotation offset = destinationAt(new Vec3(2.0, 0.0, 0.0));
        Vec3 anchor = new Vec3(280.0, 64.0, 0.0);
        Set<Relative> relativeX = Set.of(Relative.X);

        PositionMoveRotation folded = SeamTeleport.destination(TORUS, anchor, offset, relativeX);

        assertEquals(new Vec3(2.0 - WIDTH_BLOCKS, 0.0, 0.0), folded.position());
    }

    private static PositionMoveRotation destinationAt(Vec3 position) {
        return new PositionMoveRotation(position, new Vec3(0.25, 0.0, 0.0), 90.0F, 10.0F);
    }
}
