package com.exoticworlds.shape.cuboid.stretch;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.joml.Vector2d;
import org.joml.Vector2dc;
import org.junit.jupiter.api.Test;

import net.minecraft.world.phys.Vec3;

class DrawnPlaceTest {
    private static final double TOLERANCE = 1.0e-9;
    private static final double[] DISTANCES = {0.0, 2.0, 4.0, 8.0, 15.9, 16.0, 40.0};
    private static final double RADIUS = 20.0;
    private static final Vector2dc TOWARD = new Vector2d(1.0, 0.0);

    private static Vector2d at(double degrees, double radius) {
        return new Vector2d(radius * Math.cos(Math.toRadians(degrees)), radius * Math.sin(Math.toRadians(degrees)));
    }

    private static DrawnPlace held(CornerStretch stretch, Vector2dc point) {
        return DrawnPlace.of(stretch, TOWARD, point, point, CutSeat.HELD);
    }

    private static double degreesApart(double radians, double otherRadians) {
        return Math.abs(Math.toDegrees(Math.IEEEremainder(radians - otherRadians, 2.0 * Math.PI)));
    }

    @Test
    void theFarViewTurnsAnEntityWithItsGround() {
        CornerStretch far = CornerStretch.at(40.0);
        assertEquals(0.0, held(far, at(80.0, RADIUS)).rotation(), TOLERANCE);
        DrawnPlace behind = held(far, at(120.0, RADIUS));
        assertEquals(30.0, Math.toDegrees(behind.rotation()), TOLERANCE);
        assertEquals(0.0, behind.drawn().distance(at(150.0, RADIUS)), TOLERANCE);
    }

    @Test
    void bothSeatsOfTheCutGiveOnePlaceAndOneFacing() {
        for (double distance : DISTANCES) {
            CornerStretch stretch = CornerStretch.at(distance);
            for (double degrees = 95.0; degrees < 180.0; degrees += 5.0) {
                Vector2d point = at(degrees, RADIUS);
                DrawnPlace here = held(stretch, point);
                DrawnPlace twin = DrawnPlace.of(stretch, TOWARD, point, point, CutSeat.CLOCKWISE_TWIN);
                assertEquals(0.0, here.drawn().distance(twin.drawn()), TOLERANCE, degrees + " from " + distance);
                assertEquals(0.0, degreesApart(here.rotation(), twin.rotation()), 1.0e-6, degrees + " from " + distance);
            }
        }
    }

    @Test
    void aPointPastTheHalfTurnStaysOnItsChunk() {
        CornerStretch far = CornerStretch.at(40.0);
        Vector2d center = at(170.0, RADIUS);
        DrawnPlace before = DrawnPlace.of(far, TOWARD, at(179.9, RADIUS), center, CutSeat.HELD);
        DrawnPlace after = DrawnPlace.of(far, TOWARD, at(180.1, RADIUS), center, CutSeat.HELD);
        assertTrue(before.drawn().distance(after.drawn()) < 0.2);
    }

    @Test
    void placeAndFacingHaveNoStepAcrossTheTransitionLimits() {
        for (double limit : new double[] {CornerStretch.NEAR_BLOCKS, CornerStretch.FAR_BLOCKS}) {
            for (double degrees = -130.0; degrees <= 130.0; degrees += 20.0) {
                DrawnPlace inside = held(CornerStretch.at(limit - 1.0e-3), at(degrees, RADIUS));
                DrawnPlace outside = held(CornerStretch.at(limit + 1.0e-3), at(degrees, RADIUS));
                assertEquals(0.0, inside.drawn().distance(outside.drawn()), 1.0e-5);
                assertEquals(inside.rotation(), outside.rotation(), 1.0e-6);
            }
        }
    }

    @Test
    void theFacingNeedsNoAngleAtTheVertex() {
        for (double distance : DISTANCES) {
            CornerStretch stretch = CornerStretch.at(distance);
            assertEquals(new DrawnPlace(new Vector2d(), new Vector2d(), 0.0), held(stretch, new Vector2d()));
            for (double degrees = -130.0; degrees <= 130.0; degrees += 20.0) {
                assertEquals(0.0, held(stretch, at(degrees, 0.01)).rotation(), 1.0e-3);
            }
        }
    }

    @Test
    void theModelKeepsItsSizeAndComesBackFromThePicture() {
        DrawnPlace place = held(CornerStretch.at(8.0), at(120.0, RADIUS)).moved(new Vector2d(100.0, -50.0),
                new Vector2d(90.0, -40.0));
        Vec3 foot = new Vec3(place.ground().x(), 64.0, place.ground().y());
        Vec3 nose = foot.add(0.6, 1.5, -0.3);
        assertEquals(foot.distanceTo(nose), place.toPicture(foot).distanceTo(place.toPicture(nose)), TOLERANCE);
        assertEquals(0.0, nose.distanceTo(place.toGround(place.toPicture(nose))), TOLERANCE);
        assertEquals(0.0, place.drawn().distance(place.toPicture(foot).x, place.toPicture(foot).z), TOLERANCE);
    }
}
