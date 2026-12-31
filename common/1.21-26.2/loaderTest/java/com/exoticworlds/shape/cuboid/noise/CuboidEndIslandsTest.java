package com.exoticworlds.shape.cuboid.noise;

import static com.exoticworlds.shape.cuboid.fold.CuboidFixtures.carried;
import static com.exoticworlds.shape.cuboid.fold.CuboidFixtures.cuboidFold;
import static com.exoticworlds.shape.cuboid.fold.CuboidFixtures.edgeBlocks;
import static com.exoticworlds.shape.cuboid.fold.CuboidFixtures.pointBy;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.engine.noise.GenerationFoldContext;
import com.exoticworlds.engine.noise.EndIslandHeights;
import com.exoticworlds.shape.cuboid.fold.CuboidAtlas;
import com.exoticworlds.shape.cuboid.fold.CuboidEdge;
import com.exoticworlds.shape.cuboid.fold.CuboidFace;
import com.exoticworlds.shape.cuboid.fold.CuboidFace.BoxVector;
import com.exoticworlds.shape.cuboid.fold.CuboidFixtures;
import com.exoticworlds.shape.cuboid.fold.CuboidVertex;
import com.exoticworlds.shape.cuboid.model.CuboidShape;

import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.DensityFunctions;

class CuboidEndIslandsTest {
    private static final long SEED = 0x0153EL;

    private static final int CLEAR_OF_THE_MAIN_ISLAND_CHUNK = 100;
    private static final int TILE_BLOCKS = 8;
    private static final int HALF_TILE_BLOCKS = TILE_BLOCKS / 2;
    private static final int CHUNK_BLOCKS = 16;
    private static final int WINDOW_CHUNKS = 13;
    private static final int LARGEST_RING_TILES = 24;

    private static final double NO_ISLAND_DENSITY = EndIslandHeights.density(EndIslandHeights.MIN_HEIGHT_VALUE);
    private static final float LARGEST_ISLAND_SIZE = 22.0F;
    private static final double LARGEST_TILE_STEP =
            EndIslandHeights.density(LARGEST_ISLAND_SIZE) - EndIslandHeights.density(0.0F) + 1.0E-4;

    private static final CuboidAtlas ATLAS = CuboidAtlas.of(16, 24, 40, CLEAR_OF_THE_MAIN_ISLAND_CHUNK,
            CLEAR_OF_THE_MAIN_ISLAND_CHUNK);
    private static final CuboidAtlas WIDE_ATLAS = CuboidAtlas.of(40, 40, 40, CLEAR_OF_THE_MAIN_ISLAND_CHUNK,
            CLEAR_OF_THE_MAIN_ISLAND_CHUNK);

    private static final List<CuboidShape> MAIN_ISLAND_SHAPES = List.of(
            new CuboidShape(3, 3, 3), new CuboidShape(4, 6, 2), new CuboidShape(12, 10, 6));
    private static final int MAIN_ISLAND_STRIDE_BLOCKS = 3;
    private static final int CORNER_CELL_BLOCKS = 1;
    private static final double CELL_CENTER = 0.5;
    private static final float MAIN_ISLAND_HEIGHT_PER_SECTION = 8.0F;
    private static final int SECTIONS_ONE_STEP_CROSSES = 3;
    private static final double LARGEST_MAIN_ISLAND_STEP =
            EndIslandHeights.density(SECTIONS_ONE_STEP_CROSSES * MAIN_ISLAND_HEIGHT_PER_SECTION)
                    - EndIslandHeights.density(0.0F) + 1.0E-4;

    private record Islands(DensityFunction function, WorldFold fold) {
        static Islands on(CuboidAtlas atlas) {
            return new Islands(DensityFunctions.endIslands(SEED), cuboidFold(atlas));
        }

        double density(double[] flat) {
            return density(Mth.floor(flat[0]), Mth.floor(flat[1]));
        }

        double density(int blockX, int blockZ) {
            DensityFunction.FunctionContext at = new DensityFunction.SinglePointContext(blockX, 0, blockZ);
            return GenerationFoldContext.withFold(this.fold, () -> this.function.compute(at));
        }
    }

    @Test
    void theHeightStepsAcrossEveryEdgeAsItStepsInsideAFace() {
        Islands islands = Islands.on(ATLAS);
        int hits = 0;
        for (CuboidEdge edge : ATLAS.edges()) {
            CuboidFace first = CuboidFixtures.face(ATLAS, edge.first());
            for (int along = HALF_TILE_BLOCKS; along < edgeBlocks(first, edge.firstSide()); along += TILE_BLOCKS) {
                double inside = islands.density(pointBy(first, edge.firstSide(), along, -HALF_TILE_BLOCKS));
                double across = islands.density(
                        carried(edge.transform(), pointBy(first, edge.firstSide(), along, HALF_TILE_BLOCKS)));
                int where = along;
                assertTrue(Math.abs(inside - across) <= LARGEST_TILE_STEP,
                        () -> "step " + Math.abs(inside - across) + " across " + edge.first() + " to "
                                + edge.second() + " at " + where + " blocks along");
                hits += inside > NO_ISLAND_DENSITY ? 1 : 0;
            }
        }

        assertStoodOnIslands(hits, "by an edge");
    }

    private record RingEnd(BoxVector onEdge, double density) {
    }

    @Test
    void theHeightStepsAroundEveryVertexAsItStepsInsideAFace() {
        Islands islands = Islands.on(ATLAS);
        int hits = 0;
        for (CuboidVertex vertex : ATLAS.vertices()) {
            for (int ring = 1; ring <= LARGEST_RING_TILES; ring++) {
                hits += assertRingSteps(islands, vertex, ring);
            }
        }

        assertStoodOnIslands(hits, "around a vertex");
    }

    private static int assertRingSteps(Islands islands, CuboidVertex vertex, int ring) {
        List<RingEnd> ends = new ArrayList<>();
        int hits = 0;
        for (CuboidFace.Side side : vertex.faces()) {
            hits += walkRing(islands, CuboidFixtures.face(ATLAS, side), vertex.point(), ring, ends);
        }

        assertEquals(6, ends.size());
        for (RingEnd end : ends) {
            List<RingEnd> met = ends.stream()
                    .filter(other -> other != end && other.onEdge().equals(end.onEdge()))
                    .toList();
            assertEquals(1, met.size(), "ring ends meeting at one edge point of vertex " + vertex.point());
            double step = Math.abs(end.density() - met.getFirst().density());
            assertTrue(step <= LARGEST_TILE_STEP,
                    () -> "step " + step + " across an edge at vertex " + vertex.point() + ", ring " + ring);
        }

        return hits;
    }

    private static int walkRing(Islands islands, CuboidFace face, BoxVector vertex, int ring, List<RingEnd> ends) {
        int cornerX = face.boxPoint(0, 0).equals(vertex) || face.boxPoint(0, face.depthBlocks()).equals(vertex)
                ? 0
                : face.widthBlocks();
        int cornerZ = face.boxPoint(cornerX, 0).equals(vertex) ? 0 : face.depthBlocks();
        assertEquals(vertex, face.boxPoint(cornerX, cornerZ));
        int inwardX = cornerX == 0 ? 1 : -1;
        int inwardZ = cornerZ == 0 ? 1 : -1;
        int far = ring * TILE_BLOCKS - HALF_TILE_BLOCKS;
        int hits = 0;
        double previous = Double.NaN;
        for (int step = 0; step < 2 * ring - 1; step++) {
            int tilesX = Math.min(step, ring - 1);
            int tilesZ = Math.min(2 * ring - 2 - step, ring - 1);
            int localX = cornerX + inwardX * (tilesX * TILE_BLOCKS + HALF_TILE_BLOCKS);
            int localZ = cornerZ + inwardZ * (tilesZ * TILE_BLOCKS + HALF_TILE_BLOCKS);
            double density = islands.density(face.blockX(localX), face.blockZ(localZ));
            if (step > 0) {
                double moved = Math.abs(density - previous);
                assertTrue(moved <= LARGEST_TILE_STEP,
                        () -> "step " + moved + " inside " + face.side() + " at vertex " + vertex + ", ring " + ring);
            }

            previous = density;
            hits += density > NO_ISLAND_DENSITY ? 1 : 0;
        }

        ends.add(new RingEnd(face.boxPoint(cornerX, cornerZ + inwardZ * far), islands.density(
                face.blockX(cornerX + inwardX * HALF_TILE_BLOCKS), face.blockZ(cornerZ + inwardZ * far))));
        ends.add(new RingEnd(face.boxPoint(cornerX + inwardX * far, cornerZ), islands.density(
                face.blockX(cornerX + inwardX * far), face.blockZ(cornerZ + inwardZ * HALF_TILE_BLOCKS))));
        return hits;
    }

    @Test
    void aColumnWhoseWindowStaysInsideItsFaceReadsLikeNoFold() {
        Islands islands = Islands.on(WIDE_ATLAS);
        int hits = 0;
        for (CuboidFace face : WIDE_ATLAS.faces()) {
            int clear = WINDOW_CHUNKS * CHUNK_BLOCKS;
            for (int localX = clear; localX < face.widthBlocks() - clear; localX += TILE_BLOCKS) {
                for (int localZ = clear; localZ < face.depthBlocks() - clear; localZ += TILE_BLOCKS) {
                    int blockX = face.blockX(localX);
                    int blockZ = face.blockZ(localZ);
                    double plain = islands.function()
                            .compute(new DensityFunction.SinglePointContext(blockX, 0, blockZ));
                    assertEquals(plain, islands.density(blockX, blockZ),
                            () -> "at (" + blockX + ", " + blockZ + ") on " + face.side());
                    hits += plain > NO_ISLAND_DENSITY ? 1 : 0;
                }
            }
        }

        assertStoodOnIslands(hits, "inside a face");
    }

    @Test
    void onItsFaceTheMainIslandReadsLikeNoFold() {
        for (CuboidShape shape : MAIN_ISLAND_SHAPES) {
            CuboidAtlas atlas = shape.atlas();
            Islands islands = Islands.on(atlas);
            CuboidFace face = atlas.faces().stream().filter(candidate -> candidate.contains(0, 0)).findFirst()
                    .orElseThrow();
            int hits = 0;
            for (int localX = 0; localX < face.widthBlocks(); localX += MAIN_ISLAND_STRIDE_BLOCKS) {
                for (int localZ = 0; localZ < face.depthBlocks(); localZ += MAIN_ISLAND_STRIDE_BLOCKS) {
                    int blockX = face.blockX(localX);
                    int blockZ = face.blockZ(localZ);
                    double plain = islands.function()
                            .compute(new DensityFunction.SinglePointContext(blockX, 0, blockZ));
                    assertEquals(plain, islands.density(blockX, blockZ),
                            () -> "at (" + blockX + ", " + blockZ + ") of " + shape);
                    hits += plain > NO_ISLAND_DENSITY ? 1 : 0;
                }
            }

            assertStoodOnIslands(hits, "on the main island's face of " + shape);
        }
    }

    @Test
    void theMainIslandStepsAcrossEveryEdgeAsItStepsInsideAFace() {
        for (CuboidShape shape : MAIN_ISLAND_SHAPES) {
            CuboidAtlas atlas = shape.atlas();
            Islands islands = Islands.on(atlas);
            int hits = 0;
            for (CuboidEdge edge : atlas.edges()) {
                CuboidFace first = CuboidFixtures.face(atlas, edge.first());
                Direction side = edge.firstSide();
                for (int along = CORNER_CELL_BLOCKS; along < edgeBlocks(first, side) - CORNER_CELL_BLOCKS;
                        along += MAIN_ISLAND_STRIDE_BLOCKS) {
                    double inside = islands.density(pointBy(first, side, along + CELL_CENTER, -CELL_CENTER));
                    double across = islands.density(
                            carried(edge.transform(), pointBy(first, side, along + CELL_CENTER, CELL_CENTER)));
                    int where = along;
                    assertTrue(Math.abs(inside - across) <= LARGEST_MAIN_ISLAND_STEP,
                            () -> "step " + Math.abs(inside - across) + " across " + edge.first() + " " + side
                                    + " at " + where + " blocks along, " + shape);
                    hits += inside > NO_ISLAND_DENSITY ? 1 : 0;
                }
            }

            assertStoodOnIslands(hits, "by an edge of " + shape);
        }
    }

    private static void assertStoodOnIslands(int hits, String where) {
        assertTrue(hits > 0, () -> "no sample " + where + " stood on an island, so every comparison read the void");
    }
}
