package com.exoticworlds.shape.cuboid.stretch;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.exoticworlds.shape.cuboid.fold.CuboidAtlas;
import com.exoticworlds.shape.cuboid.fold.CuboidFace;
import com.exoticworlds.shape.cuboid.fold.CuboidFace.BoxVector;
import com.exoticworlds.shape.cuboid.fold.CuboidVertex;

class VertexApproachTest {
    private static final double TOLERANCE = 1.0e-9;
    private static final CuboidAtlas ATLAS = CuboidAtlas.of(16, 24, 20, -3, 5);

    @Test
    void theThreeFacesOfAVertexFollowEachOtherAroundIt() {
        for (CuboidVertex vertex : ATLAS.vertices()) {
            boolean[] taken = new boolean[3];
            for (CuboidFace face : ATLAS.faces()) {
                if (vertex.faces().contains(face.side())) {
                    double cone = Math.toDegrees(approachOn(face, vertex.point(), 5.0, 5.0).coneAngle());
                    int sector = (int) (cone / 90.0);
                    assertEquals(45.0, cone - 90.0 * sector, TOLERANCE);
                    taken[sector] = true;
                }
            }

            assertTrue(taken[0] && taken[1] && taken[2], "faces share a sector at " + vertex);
        }
    }

    @Test
    void crossingAnEdgeContinuesTheConeAngle() {
        for (CuboidVertex vertex : ATLAS.vertices()) {
            double[] starts = new double[3];
            for (CuboidFace face : ATLAS.faces()) {
                if (!vertex.faces().contains(face.side())) {
                    continue;
                }

                for (double[] point : new double[][] {{0.01, 8.0}, {8.0, 0.01}}) {
                    VertexApproach approach = approachOn(face, vertex.point(), point[0], point[1]);
                    double cone = Math.toDegrees(approach.coneAngle());
                    int edge = (int) Math.round(cone / 90.0);
                    assertEquals(90.0 * edge, cone, 0.1);
                    starts[edge % 3] += boxEdgeCode(face, vertex.point(), point) * (edge * 90.0 > cone ? 1 : -1);
                }
            }

            for (double balance : starts) {
                assertEquals(0.0, balance, "two sides of an edge differ at " + vertex);
            }
        }
    }

    @Test
    void theExactVertexHasADirection() {
        for (CuboidFace face : ATLAS.faces()) {
            VertexApproach approach = VertexApproach.nearest(ATLAS, face.minBlockX(), face.minBlockZ());
            assertNotNull(approach);
            assertEquals(0.0, approach.distance());
            assertEquals(45.0, Math.toDegrees(approach.coneAngle()) % 90.0, TOLERANCE);
        }
    }

    private static double boxEdgeCode(CuboidFace face, BoxVector corner, double[] local) {
        int[] sign = signsOf(face, corner);
        BoxVector along = local[0] > local[1] ? face.alongX() : face.alongZ();
        int direction = local[0] > local[1] ? sign[0] : sign[1];
        return direction * (along.a() + 10.0 * along.b() + 100.0 * along.c());
    }

    private static int[] signsOf(CuboidFace face, BoxVector corner) {
        for (int signX : new int[] {1, -1}) {
            for (int signZ : new int[] {1, -1}) {
                if (face.boxPoint(signX > 0 ? 0 : face.widthBlocks(), signZ > 0 ? 0 : face.depthBlocks())
                        .equals(corner)) {
                    return new int[] {signX, signZ};
                }
            }
        }

        throw new IllegalArgumentException(face.side() + " has no corner at " + corner);
    }

    private static VertexApproach approachOn(CuboidFace face, BoxVector corner, double inX, double inZ) {
        int[] sign = signsOf(face, corner);
        double x = face.minBlockX() + (sign[0] > 0 ? inX : face.widthBlocks() - inX);
        double z = face.minBlockZ() + (sign[1] > 0 ? inZ : face.depthBlocks() - inZ);
        VertexApproach approach = VertexApproach.nearest(ATLAS, x, z);
        assertNotNull(approach);
        assertEquals(corner, approach.vertex());
        return approach;
    }
}
