package com.exoticworlds.compat.map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import org.junit.jupiter.api.Test;

import com.exoticworlds.shape.flat.model.FlatShape;
import com.exoticworlds.shape.flat.model.ShapeFixtures;
import com.exoticworlds.core.option.ShapeOptions;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.fold.WorldFolds;
import com.exoticworlds.shape.flat.model.WorldLoopBounds;
import com.exoticworlds.shape.flat.model.WorldLoopBounds.AxisBounds;
import com.exoticworlds.shape.flat.fold.DeckGroupFold;

import net.minecraft.core.Direction;

class AtlasCenterSeatTest {
    private static final AxisBounds.Looped TINY = new AxisBounds.Looped(-16, 16);

    @Test
    void aCenterSeatsOnTheCopyNearestThePoint() {
        WorldFold fold = WorldFolds.of(ShapeFixtures.torus(new WorldLoopBounds(TINY, TINY)));
        assertEquals(256, AtlasCenterSeat.toward(fold, Direction.Axis.X, -256, 0, 300.0, 0.0),
                "the map on the lower bound sits a lap up beside a point past the upper seam");
        assertEquals(-256, AtlasCenterSeat.toward(fold, Direction.Axis.X, -256, 0, -200.0, 0.0),
                "a point inside the world keeps the canonical center");
        assertEquals(-512, AtlasCenterSeat.toward(fold, Direction.Axis.Z, 0, 0, 0.0, -600.0),
                "Z seats the same way below the lower seam");
    }

    @Test
    void bothAxesSeatTogetherOnASkewedTorus() {
        WorldFold fold = new DeckGroupFold(FlatShape.latticeTorus(new WorldLoopBounds(TINY, TINY), 8),
                ShapeOptions.DEFAULT);
        assertEquals(512, AtlasCenterSeat.toward(fold, Direction.Axis.Z, 0, 0, 0.0, 500.0),
                "the center a lap up in Z");
        assertEquals(128, Math.abs(AtlasCenterSeat.toward(fold, Direction.Axis.X, 0, 0, 0.0, 500.0)),
                "the same seat moves X by the skew");
    }

    @Test
    void aCylinderLeavesItsUnboundedAxis() {
        WorldFold fold = WorldFolds.of(ShapeFixtures.cylinder(new WorldLoopBounds(TINY, AxisBounds.Unbounded.INSTANCE)));
        assertEquals(512, AtlasCenterSeat.toward(fold, Direction.Axis.X, 0, 4000, 500.0, -4000.0),
                "X seats a lap up");
        assertEquals(4000, AtlasCenterSeat.toward(fold, Direction.Axis.Z, 0, 4000, 500.0, -4000.0),
                "Z keeps the center however far the point is");
    }

    @Test
    void anUnwrappedLevelKeepsTheCenter() {
        assertEquals(-256, AtlasCenterSeat.toward(null, Direction.Axis.X, -256, 0, 300.0, 0.0),
                "no fold, no seat");
    }

    @Test
    void theCentersOfOneGroundMeetInsideTheWorld() {
        WorldFold fold = WorldFolds.of(ShapeFixtures.torus(new WorldLoopBounds(TINY, TINY)));
        assertOneGround(fold, 256, 256, -256, -256);
        assertOneGround(fold, 192, 192, -320, -320);
        assertOneGround(fold, 448, 448, -576, -576);
        assertEquals(128, AtlasCenterSeat.insideWorld(fold, Direction.Axis.X, 128, 0),
                "a center inside the world stays");
    }

    @Test
    void aLapOfASkewedTorusMovesBothAxesOfTheCenter() {
        WorldFold fold = new DeckGroupFold(FlatShape.latticeTorus(new WorldLoopBounds(TINY, TINY), 8),
                ShapeOptions.DEFAULT);
        int movedX = AtlasCenterSeat.toward(fold, Direction.Axis.X, 0, -256, 0.0, 256.0);
        assertEquals(128, Math.abs(movedX), "the copy a lap up in Z stands the skew aside");
        assertOneGround(fold, 0, -256, movedX, 256);
    }

    @Test
    void aCylinderFoldsTheCenterOnItsLoopedAxisAlone() {
        WorldFold fold = WorldFolds.of(ShapeFixtures.cylinder(new WorldLoopBounds(TINY, AxisBounds.Unbounded.INSTANCE)));
        assertOneGround(fold, 256, 3968, -256, 3968);
        assertEquals(3968, AtlasCenterSeat.insideWorld(fold, Direction.Axis.Z, 256, 3968), "Z keeps the center");
    }

    @Test
    void centersOffTheMapGridStayApart() {
        WorldFold fold = WorldFolds.of(ShapeFixtures.torus(1875));
        int past = AtlasCenterSeat.insideWorld(fold, Direction.Axis.X, 14976, 0);
        int before = AtlasCenterSeat.insideWorld(fold, Direction.Axis.X, -14976, 0);
        assertNotEquals(past, before, "maps that overlap in part are two maps");
    }

    @Test
    void anUnwrappedLevelKeepsTheCenterItWasGiven() {
        assertEquals(256, AtlasCenterSeat.insideWorld(null, Direction.Axis.X, 256, 0), "no fold, no move");
    }

    private static void assertOneGround(WorldFold fold, int firstX, int firstZ, int secondX, int secondZ) {
        for (Direction.Axis axis : new Direction.Axis[] {Direction.Axis.X, Direction.Axis.Z}) {
            assertEquals(AtlasCenterSeat.insideWorld(fold, axis, firstX, firstZ),
                    AtlasCenterSeat.insideWorld(fold, axis, secondX, secondZ),
                    "both centers name one ground on " + axis);
        }
    }
}
