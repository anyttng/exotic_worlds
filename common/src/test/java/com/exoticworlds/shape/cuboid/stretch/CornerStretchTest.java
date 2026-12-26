package com.exoticworlds.shape.cuboid.stretch;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.joml.Vector2d;
import org.junit.jupiter.api.Test;

class CornerStretchTest {
    private static final double TOLERANCE = 1.0e-9;
    private static final double CUT_DEGREES = 135.0;
    private static final double[] DISTANCES = {0.0, 2.0, 4.0, 4.5, 8.0, 12.0, 15.9, 16.0, 40.0};
    private static final double TURN = Math.toRadians(25.0);
    private static final double RADIUS = 20.0;

    private static double drawnDegrees(CornerStretch stretch, double degrees) {
        double angle = Math.toRadians(degrees);
        return Math.toDegrees(angle + stretch.rotationAt(angle));
    }

    private static CornerStretch at(double distance) {
        return new CornerStretch(CornerStretch.farWeightAt(distance), 0.0);
    }

    @Test
    void theFarRuleKeepsTheFrontAndDoublesTheRear() {
        for (double degrees : new double[] {-90.0, -45.0, 0.0, 30.0, 90.0}) {
            assertEquals(degrees, drawnDegrees(at(16.0), degrees), TOLERANCE);
        }

        assertEquals(110.0, drawnDegrees(at(16.0), 100.0), TOLERANCE);
        assertEquals(-110.0, drawnDegrees(at(16.0), -100.0), TOLERANCE);
        assertEquals(180.0, drawnDegrees(at(16.0), CUT_DEGREES), TOLERANCE);
        assertEquals(-180.0, drawnDegrees(at(16.0), -CUT_DEGREES), TOLERANCE);
    }

    @Test
    void theNearRuleGivesEachFaceAThirdOfTheTurn() {
        for (double distance : new double[] {0.0, 1.0, 4.0}) {
            for (double degrees = -CUT_DEGREES; degrees < CUT_DEGREES; degrees += 90.0) {
                assertEquals(120.0, drawnDegrees(at(distance), degrees + 90.0) - drawnDegrees(at(distance), degrees),
                        TOLERANCE);
            }
        }
    }

    @Test
    void theMapCoversTheFullTurnOnceAndInOrder() {
        for (double distance : DISTANCES) {
            CornerStretch stretch = at(distance);
            double previous = drawnDegrees(stretch, -CUT_DEGREES);
            for (double degrees = -CUT_DEGREES + 0.5; degrees <= CUT_DEGREES; degrees += 0.5) {
                double drawn = drawnDegrees(stretch, degrees);
                assertTrue(drawn > previous, "order is lost at " + degrees + " from " + distance + " blocks");
                previous = drawn;
            }

            assertEquals(360.0, drawnDegrees(stretch, CUT_DEGREES) - drawnDegrees(stretch, -CUT_DEGREES), TOLERANCE);
        }
    }

    @Test
    void theWeightHasNoStepAtEitherLimit() {
        assertEquals(0.0, CornerStretch.farWeightAt(4.0));
        assertEquals(1.0, CornerStretch.farWeightAt(16.0));
        assertEquals(0.0, CornerStretch.farWeightAt(4.001), 1.0e-6);
        assertEquals(1.0, CornerStretch.farWeightAt(15.999), 1.0e-6);
    }

    @Test
    void bothPlacesOfACutChunkDrawEveryPointAtOnePlace() {
        Vector2d toward = new Vector2d(1.0, 0.0);
        for (double distance : DISTANCES) {
            CornerStretch stretch = new CornerStretch(CornerStretch.farWeightAt(distance), TURN);
            for (double degrees = 95.0; degrees < 180.0; degrees += 5.0) {
                Vector2d point = new Vector2d(RADIUS * Math.cos(Math.toRadians(degrees)),
                        RADIUS * Math.sin(Math.toRadians(degrees)));
                Vector2d drawn = stretch.drawnOffset(toward, point);
                Vector2d twin = stretch.drawnOffset(toward, CutSeat.twinOf(point, true));
                assertEquals(0.0, drawn.distance(twin), TOLERANCE, degrees + " from " + distance + " blocks");
            }
        }
    }

    @Test
    void exactlyOneOfTheTwoPlacesIsDrawn() {
        Vector2d toward = new Vector2d(1.0, 0.0);
        for (int x = -40; x < 0; x += 16) {
            for (int z = 8; z <= 40; z += 16) {
                Vector2d chunk = new Vector2d(x, z);
                Vector2d twin = CutSeat.twinOf(chunk, true);
                assertEquals(chunk, CutSeat.twinOf(twin, false));
                assertTrue(CutSeat.isTwinDrawn(toward, chunk, twin) != CutSeat.isTwinDrawn(toward, twin, chunk));
            }
        }
    }

    @Test
    void theRadiusIsKeptAndTheVertexStaysFixed() {
        CornerStretch stretch = new CornerStretch(0.4, TURN);
        Vector2d toward = new Vector2d(3.0, -2.0);
        for (int degrees = 0; degrees < 360; degrees += 15) {
            Vector2d point = new Vector2d(RADIUS * Math.cos(Math.toRadians(degrees)),
                    RADIUS * Math.sin(Math.toRadians(degrees)));
            assertEquals(RADIUS, stretch.drawnOffset(toward, point).length(), TOLERANCE);
        }

        assertEquals(0.0, stretch.drawnOffset(toward, new Vector2d()).length());
    }
}
