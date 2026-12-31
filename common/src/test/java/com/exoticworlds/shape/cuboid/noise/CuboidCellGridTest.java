package com.exoticworlds.shape.cuboid.noise;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.exoticworlds.engine.noise.NoiseConstants;
import com.exoticworlds.shape.cuboid.fold.CuboidAtlas;
import com.exoticworlds.shape.cuboid.fold.CuboidEdge;
import com.exoticworlds.shape.cuboid.fold.CuboidFace;
import com.exoticworlds.shape.cuboid.fold.CuboidFixtures;

import net.minecraft.core.Direction;
import net.minecraft.util.Mth;

class CuboidCellGridTest {
    private static final int TYPE_CELL_WIDTH_BLOCKS = NoiseConstants.AQUIFER_FLUID_TYPE_CELL_WIDTH_BLOCKS;
    private static final int LEVEL_CELL_WIDTH_BLOCKS = NoiseConstants.AQUIFER_FLUID_LEVEL_CELL_WIDTH_BLOCKS;

    private static final int X_STEP = 7;
    private static final int Z_STEP = 5;
    private static final double BLOCK_CENTER = 0.5;

    @Test
    void everyBlockOfAFaceLandsInACellLyingWholeInThatFace() {
        for (CuboidAtlas atlas : CuboidFixtures.atlases()) {
            for (int vanillaCellWidth : new int[] {TYPE_CELL_WIDTH_BLOCKS, LEVEL_CELL_WIDTH_BLOCKS}) {
                CuboidCellGrid grid = CuboidCellGrid.of(atlas, vanillaCellWidth);
                for (CuboidFace face : atlas.faces()) {
                    assertCellsLieWholeIn(atlas, grid, face);
                }
            }
        }
    }

    @Test
    void theCellsOnEitherSideOfAnEdgeShareIt() {
        for (CuboidAtlas atlas : CuboidFixtures.atlases()) {
            for (int vanillaCellWidth : new int[] {TYPE_CELL_WIDTH_BLOCKS, LEVEL_CELL_WIDTH_BLOCKS}) {
                CuboidCellGrid grid = CuboidCellGrid.of(atlas, vanillaCellWidth);
                for (CuboidEdge edge : atlas.edges()) {
                    assertCellsShare(atlas, grid, edge);
                }
            }
        }
    }

    @Test
    void edgesOfWholeFourChunksKeepTheSixtyFourBlockGrid() {
        CuboidCellGrid grid = CuboidCellGrid.of(CuboidAtlas.of(16, 24, 40, CuboidFixtures.MIN_CHUNK_X,
                CuboidFixtures.MIN_CHUNK_Z), TYPE_CELL_WIDTH_BLOCKS);

        assertEquals(TYPE_CELL_WIDTH_BLOCKS, grid.aCellWidth());
        assertEquals(TYPE_CELL_WIDTH_BLOCKS, grid.bCellWidth());
        assertEquals(TYPE_CELL_WIDTH_BLOCKS, grid.cCellWidth());
    }

    @Test
    void eachBoxAxisTakesItsOwnWidth() {
        CuboidCellGrid grid = CuboidCellGrid.of(CuboidAtlas.of(18, 16, 101, CuboidFixtures.MIN_CHUNK_X,
                CuboidFixtures.MIN_CHUNK_Z), TYPE_CELL_WIDTH_BLOCKS);

        assertEquals(72, grid.aCellWidth());
        assertEquals(TYPE_CELL_WIDTH_BLOCKS, grid.bCellWidth());
        assertEquals(101, grid.cCellWidth());
    }

    @Test
    void aBlockOutsideEveryFaceIsRefused() {
        CuboidAtlas atlas = CuboidAtlas.of(3, 5, 2, CuboidFixtures.MIN_CHUNK_X, CuboidFixtures.MIN_CHUNK_Z);
        CuboidCellGrid grid = CuboidCellGrid.of(atlas, TYPE_CELL_WIDTH_BLOCKS);
        CuboidFace top = CuboidFixtures.face(atlas, CuboidFace.Side.TOP);

        assertThrows(IllegalArgumentException.class,
                () -> grid.cellOriginX(top.blockX(top.widthBlocks()), top.blockZ(0)));
    }

    private static void assertCellsLieWholeIn(CuboidAtlas atlas, CuboidCellGrid grid, CuboidFace face) {
        int xCellWidth = grid.xCellWidth(face);
        int zCellWidth = grid.zCellWidth(face);
        assertEquals(0, face.widthBlocks() % xCellWidth, "x cells of " + face.side());
        assertEquals(0, face.depthBlocks() % zCellWidth, "z cells of " + face.side());

        for (int localX = 0; localX < face.widthBlocks(); localX += X_STEP) {
            for (int localZ = 0; localZ < face.depthBlocks(); localZ += Z_STEP) {
                int blockX = face.blockX(localX);
                int blockZ = face.blockZ(localZ);
                int originX = grid.cellOriginX(blockX, blockZ);
                int originZ = grid.cellOriginZ(blockX, blockZ);
                String at = "at " + localX + ", " + localZ + " on " + face.side();
                assertTrue(originX <= blockX && blockX < originX + xCellWidth, at);
                assertTrue(originZ <= blockZ && blockZ < originZ + zCellWidth, at);
                assertSame(face, atlas.faceAt(originX, originZ), at);
                assertSame(face, atlas.faceAt(originX + xCellWidth - 1, originZ + zCellWidth - 1), at);
            }
        }
    }

    private static void assertCellsShare(CuboidAtlas atlas, CuboidCellGrid grid, CuboidEdge edge) {
        CuboidFace first = CuboidFixtures.face(atlas, edge.first());
        CuboidFace second = CuboidFixtures.face(atlas, edge.second());
        for (int along = 0; along < CuboidFixtures.edgeBlocks(first, edge.firstSide()); along++) {
            double[] inside = CuboidFixtures.pointBy(first, edge.firstSide(), along + BLOCK_CENTER,
                    -BLOCK_CENTER);
            double[] across = CuboidFixtures.carried(edge.transform(),
                    CuboidFixtures.pointBy(first, edge.firstSide(), along + BLOCK_CENTER, BLOCK_CENTER));
            double[][] carried = edgeSpan(grid, first, edge.firstSide(), inside);
            carried[0] = CuboidFixtures.carried(edge.transform(), carried[0]);
            carried[1] = CuboidFixtures.carried(edge.transform(), carried[1]);
            double[][] met = edgeSpan(grid, second, edge.secondSide(), across);
            assertTrue((samePoint(carried[0], met[0]) && samePoint(carried[1], met[1]))
                    || (samePoint(carried[0], met[1]) && samePoint(carried[1], met[0])),
                    "block " + along + " of " + edge.first() + " to " + edge.second());
        }
    }

    private static double[][] edgeSpan(CuboidCellGrid grid, CuboidFace face, Direction side, double[] point) {
        int blockX = Mth.floor(point[0]);
        int blockZ = Mth.floor(point[1]);
        boolean alongZ = CuboidFixtures.runsAlongZ(side);
        int start = alongZ
                ? face.localZ(grid.cellOriginZ(blockX, blockZ))
                : face.localX(grid.cellOriginX(blockX, blockZ));
        int width = alongZ ? grid.zCellWidth(face) : grid.xCellWidth(face);
        return new double[][] {
                CuboidFixtures.pointBy(face, side, start, 0.0),
                CuboidFixtures.pointBy(face, side, start + width, 0.0)};
    }

    private static boolean samePoint(double[] first, double[] second) {
        return first[0] == second[0] && first[1] == second[1];
    }
}
