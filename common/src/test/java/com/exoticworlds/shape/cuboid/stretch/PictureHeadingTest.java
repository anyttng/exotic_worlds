package com.exoticworlds.shape.cuboid.stretch;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.joml.Vector2d;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import com.exoticworlds.shape.cuboid.fold.CuboidFace.BoxVector;

class PictureHeadingTest {
    private static final BoxVector VERTEX = new BoxVector(0, 0, 0);
    private static final double TICK_STEP_BLOCKS = 0.25;
    private static final double START_BLOCKS = 24.0;
    private static final double AHEAD_BLOCKS = 56.0;
    private static final double CUT = Math.toRadians(135.0);
    private static final double CONE = Math.toRadians(270.0);

    private static final class Walker {
        private final PictureHeading picture = new PictureHeading();
        private double x;
        private double z;
        private double heading;
        private double clientAngle;

        Walker(double x, double z, double heading) {
            this.x = x;
            this.z = z;
            this.heading = heading;
            this.clientAngle = Math.atan2(z, x);
            look();
        }

        double distance() {
            return Math.hypot(this.x, this.z);
        }

        double look() {
            double turn = this.picture.advance(VERTEX, distance(), this.clientAngle, this.clientAngle, this.heading);
            this.heading += turn;
            return turn;
        }

        double step(double blocks) {
            this.x += blocks * Math.cos(this.heading);
            this.z += blocks * Math.sin(this.heading);
            this.clientAngle += Math.IEEEremainder(Math.atan2(this.z, this.x) - this.clientAngle, 2.0 * Math.PI);
            return look();
        }

        double blocksTo(double coneAngle, double radius) {
            double between = Math.IEEEremainder(coneAngle - this.clientAngle, CONE);
            return Math.sqrt(Math.max(0.0, distance() * distance() + radius * radius
                    - 2.0 * distance() * radius * Math.cos(between)));
        }
    }

    private static double angleDrawnAt(CornerStretch stretch, double drawn) {
        double low = -CUT;
        double high = CUT;
        for (int halving = 0; halving < 60; halving++) {
            double middle = (low + high) / 2.0;
            if (middle + stretch.rotationAt(middle) < drawn) {
                low = middle;
            } else {
                high = middle;
            }
        }

        return (low + high) / 2.0;
    }

    @Test
    void theViewShowsAheadWhereAForwardStepGoes() {
        double step = 1.0e-4;
        for (double distance = 0.5; distance <= 16.0; distance += 0.5) {
            for (int degrees = 0; degrees < 360; degrees += 15) {
                double heading = Math.toRadians(degrees);
                Walker walker = new Walker(distance, 0.0, heading);
                Vector2d toward = new Vector2d(distance, 0.0);
                Vector2d ahead = new Vector2d(distance + step * Math.cos(heading), step * Math.sin(heading));
                Vector2d drawn = CornerStretch.at(distance).drawnOffset(toward, ahead).sub(toward);
                double off = Math.IEEEremainder(
                        Math.atan2(drawn.y, drawn.x) - walker.picture.shownHeading(heading), 2.0 * Math.PI);
                assertEquals(0.0, Math.toDegrees(off), 1.0, degrees + " degrees at " + distance + " blocks");
            }
        }
    }

    @ParameterizedTest
    @CsvSource({"0.05, 0.3", "1.0, 0.8", "2.0, 1.3", "4.0, 2.6", "8.0, 6.8"})
    void theThingAheadIsReachedPastTheVertex(double miss, double reachedBlocks) {
        Walker walker = new Walker(START_BLOCKS, miss, Math.PI);
        double drawnX = START_BLOCKS - AHEAD_BLOCKS;
        double seen = Math.IEEEremainder(Math.atan2(miss, drawnX) - walker.clientAngle, 2.0 * Math.PI);
        double target = walker.clientAngle + angleDrawnAt(CornerStretch.at(walker.distance()), seen);
        double radius = Math.hypot(drawnX, miss);
        double closest = Double.MAX_VALUE;
        for (double walked = 0.0; walked < AHEAD_BLOCKS + 5.0; walked += TICK_STEP_BLOCKS) {
            walker.step(TICK_STEP_BLOCKS);
            closest = Math.min(closest, walker.blocksTo(target, radius));
        }

        assertTrue(closest <= reachedBlocks, "passed " + closest + " blocks from the thing ahead");
    }

    @Test
    void aStandingPlayerAndAFarOneAreNotTurned() {
        Walker near = new Walker(2.0, 1.0, 2.0);
        assertEquals(0.0, near.look(), 1.0e-9);
        Walker far = new Walker(20.0, 0.0, Math.PI / 2.0);
        assertEquals(0.0, far.step(3.0));
    }

    @Test
    void aMoveThatIsNoStepTurnsNobody() {
        PictureHeading picture = new PictureHeading();
        picture.advance(VERTEX, 2.0, 0.0, 0.0, 1.0);
        assertEquals(0.0, picture.advance(VERTEX, 2.0, 0.5, 0.5 + Math.PI / 2.0, 1.0), "another client frame");
        assertEquals(0.0, picture.advance(new BoxVector(1, 0, 0), 2.0, 1.0, 1.0 + Math.PI / 2.0, 1.0),
                "another vertex");
        assertEquals(0.0, picture.advance(new BoxVector(1, 0, 0), 14.0, 1.2, 1.2 + Math.PI / 2.0, 1.0), "a teleport");
        picture.forget();
        assertEquals(1.0, picture.shownHeading(1.0));
    }
}
