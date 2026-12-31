package com.exoticworlds.engine.noise;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.fold.WorldFolds;
import com.exoticworlds.shape.cuboid.fold.CuboidAtlas;
import com.exoticworlds.shape.cuboid.fold.CuboidFace;
import com.exoticworlds.shape.cuboid.fold.CuboidFixtures;
import com.exoticworlds.shape.flat.model.FlatShape;
import com.exoticworlds.shape.flat.model.ShapeFixtures;
import com.exoticworlds.shape.flat.model.WorldLoopBounds;
import com.exoticworlds.shape.flat.model.WorldLoopBounds.AxisBounds;
import com.exoticworlds.engine.mechanics.ShapeMechanics;
import com.exoticworlds.shape.StartupRegistrations;

class AquiferCellGridTest {
    private static final int[] VANILLA_CELL_WIDTHS = {
            NoiseConstants.AQUIFER_FLUID_LEVEL_CELL_WIDTH_BLOCKS, NoiseConstants.AQUIFER_FLUID_TYPE_CELL_WIDTH_BLOCKS};
    private static final int REACH_BLOCKS = 1700;
    private static final int X_STEP = 13;
    private static final int Z_STEP = 17;
    private static final long HASH_FACTOR = 31L;

    private static final WorldLoopBounds UNEVEN =
            new WorldLoopBounds(new AxisBounds.Looped(-9, 9), new AxisBounds.Looped(-50, 51));
    private static final WorldLoopBounds X_ONLY =
            new WorldLoopBounds(new AxisBounds.Looped(-9, 9), AxisBounds.Unbounded.INSTANCE);

    @BeforeAll
    static void registerShapes() {
        StartupRegistrations.options();
    }

    @Test
    void everyShapeKeepsItsCellOrigins() {
        assertEquals("torus -1936658921693777688, skewed -430325590518644530, cylinder -6513700428421290240,"
                + " cuboid 794061896581283296",
                "torus " + flatHash(WorldFolds.of(ShapeFixtures.torus(UNEVEN)))
                        + ", skewed " + flatHash(WorldFolds.of(FlatShape.latticeTorus(UNEVEN, 5)))
                        + ", cylinder " + flatHash(WorldFolds.of(ShapeFixtures.cylinder(X_ONLY)))
                        + ", cuboid " + cuboidHash());
    }

    private static long flatHash(WorldFold fold) {
        long hash = 0L;
        for (int vanillaCellWidth : VANILLA_CELL_WIDTHS) {
            AquiferCellGrid grid = gridOf(fold, vanillaCellWidth);
            for (int x = -REACH_BLOCKS; x < REACH_BLOCKS; x += X_STEP) {
                for (int z = -REACH_BLOCKS; z < REACH_BLOCKS; z += Z_STEP) {
                    hash = withOrigin(hash, grid, x, z);
                }
            }
        }

        return hash;
    }

    private static long cuboidHash() {
        CuboidAtlas atlas = CuboidAtlas.of(18, 16, 101, CuboidFixtures.MIN_CHUNK_X, CuboidFixtures.MIN_CHUNK_Z);
        WorldFold fold = CuboidFixtures.cuboidFold(atlas);
        long hash = 0L;
        for (int vanillaCellWidth : VANILLA_CELL_WIDTHS) {
            AquiferCellGrid grid = gridOf(fold, vanillaCellWidth);
            for (CuboidFace face : atlas.faces()) {
                for (int localX = 0; localX < face.widthBlocks(); localX += X_STEP) {
                    for (int localZ = 0; localZ < face.depthBlocks(); localZ += Z_STEP) {
                        hash = withOrigin(hash, grid, face.blockX(localX), face.blockZ(localZ));
                    }
                }
            }
        }

        return hash;
    }

    private static AquiferCellGrid gridOf(WorldFold fold, int vanillaCellWidth) {
        return ShapeMechanics.of(fold).createAquiferCellGrid(vanillaCellWidth);
    }

    private static long withOrigin(long hash, AquiferCellGrid grid, int x, int z) {
        return (hash * HASH_FACTOR + grid.cellOriginX(x, z)) * HASH_FACTOR + grid.cellOriginZ(x, z);
    }
}
