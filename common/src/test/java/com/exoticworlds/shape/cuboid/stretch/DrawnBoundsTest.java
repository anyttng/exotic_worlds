package com.exoticworlds.shape.cuboid.stretch;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.joml.Vector2d;
import org.junit.jupiter.api.Test;

class DrawnBoundsTest {
    private static final double TOLERANCE = 1.0e-9;
    private static final double[] DISTANCES = {0.0, 2.0, 4.0, 9.0, 15.9, 16.0, 40.0};
    private static final int SECTION_BLOCKS = 16;
    private static final int REACH_BLOCKS = 48;
    private static final int RAY_STEP_DEGREES = 23;

    private static Vector2d shaderPoint(CornerStretch stretch, double ray, double x, double z, double sectionX,
            double sectionZ) {
        double center = Math.IEEEremainder(Math.atan2(sectionZ + 8.0, sectionX + 8.0) - ray, 2.0 * Math.PI);
        double angle = center + Math.IEEEremainder(Math.atan2(z, x) - ray - center, 2.0 * Math.PI);
        double far = Math.signum(angle) * Math.max(Math.abs(angle) - Math.PI / 2.0, 0.0);
        double drawn = ray + angle + angle / 3.0 * (1.0 - stretch.farWeight()) + far * stretch.farWeight();
        double radius = Math.hypot(x, z);
        return new Vector2d(radius * Math.cos(drawn), radius * Math.sin(drawn));
    }

    private static void assertHolds(DrawnBounds bounds, Vector2d point, String at) {
        assertTrue(point.x >= bounds.minX() - TOLERANCE && point.x <= bounds.maxX() + TOLERANCE
                && point.y >= bounds.minZ() - TOLERANCE && point.y <= bounds.maxZ() + TOLERANCE,
                () -> point + " is outside " + bounds + " " + at);
    }

    private static void assertSectionHeld(CornerStretch stretch, double ray, DrawnBounds bounds, int sectionX,
            int sectionZ) {
        for (int x = 0; x <= SECTION_BLOCKS; x += 2) {
            for (int z = 0; z <= SECTION_BLOCKS; z += 2) {
                assertHolds(bounds, shaderPoint(stretch, ray, sectionX + x, sectionZ + z, sectionX, sectionZ),
                        "section " + sectionX + "," + sectionZ + " ray " + ray + " weight " + stretch.farWeight());
            }
        }
    }

    private static DrawnBounds boundsOf(CornerStretch stretch, double ray, int minX, int minZ, int width) {
        return DrawnBounds.of(stretch, new Vector2d(Math.cos(ray), Math.sin(ray)),
                new DrawnBounds(minX, minZ, minX + width, minZ + width));
    }

    @Test
    void everyDrawnPointOfASectionIsInItsBounds() {
        for (double distance : DISTANCES) {
            CornerStretch stretch = CornerStretch.at(distance);
            for (int degrees = 0; degrees < 360; degrees += RAY_STEP_DEGREES) {
                double ray = Math.toRadians(degrees);
                for (int x = -REACH_BLOCKS; x < REACH_BLOCKS; x += SECTION_BLOCKS) {
                    for (int z = -REACH_BLOCKS; z < REACH_BLOCKS; z += SECTION_BLOCKS) {
                        assertSectionHeld(stretch, ray, boundsOf(stretch, ray, x, z, SECTION_BLOCKS), x, z);
                    }
                }
            }
        }
    }

    @Test
    void theBoundsOfAWiderBoxHoldEverySectionInIt() {
        int width = 2 * SECTION_BLOCKS;
        for (double distance : DISTANCES) {
            CornerStretch stretch = CornerStretch.at(distance);
            for (int degrees = 0; degrees < 360; degrees += RAY_STEP_DEGREES) {
                double ray = Math.toRadians(degrees);
                for (int x = -REACH_BLOCKS; x < REACH_BLOCKS; x += width) {
                    for (int z = -REACH_BLOCKS; z < REACH_BLOCKS; z += width) {
                        DrawnBounds bounds = boundsOf(stretch, ray, x, z, width);
                        for (int part = 0; part < 4; part++) {
                            assertSectionHeld(stretch, ray, bounds, x + part % 2 * SECTION_BLOCKS,
                                    z + part / 2 * SECTION_BLOCKS);
                        }
                    }
                }
            }
        }
    }

    @Test
    void aSectionBeyondTheVertexIsNotWidenedToTheWholeView() {
        DrawnBounds bounds = boundsOf(CornerStretch.at(40.0), 0.0, 64, 0, SECTION_BLOCKS);
        assertEquals(64.0, bounds.minX(), 2.0);
        assertEquals(Math.hypot(80.0, 16.0), bounds.maxX(), TOLERANCE);
        assertEquals(0.0, bounds.minZ(), TOLERANCE);
        assertTrue(bounds.maxZ() < 21.0);
    }
}
