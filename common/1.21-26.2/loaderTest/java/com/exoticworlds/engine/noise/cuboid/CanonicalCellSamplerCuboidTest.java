package com.exoticworlds.engine.noise.cuboid;

import static com.exoticworlds.core.fold.cuboid.CuboidFixtures.MIN_CHUNK_X;
import static com.exoticworlds.core.fold.cuboid.CuboidFixtures.MIN_CHUNK_Z;
import static com.exoticworlds.core.fold.cuboid.CuboidFixtures.cuboidFold;
import static com.exoticworlds.engine.noise.DensityFunctionFixture.NOISE_DATA;
import static com.exoticworlds.engine.noise.DensityFunctionFixture.SEED;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Set;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.fold.cuboid.CuboidAtlas;
import com.exoticworlds.core.fold.cuboid.CuboidFace;
import com.exoticworlds.engine.noise.CanonicalCellSampler;
import com.exoticworlds.engine.noise.GenerationFoldContext;
import com.exoticworlds.engine.noise.NoiseConstants;
import com.exoticworlds.shape.StartupRegistrations;
import com.exoticworlds.shape.cuboid.noise.CuboidCellGrid;

import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.DensityFunctions;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.synth.NormalNoise;

class CanonicalCellSamplerCuboidTest {
    private static final int CELL_Y = 3;
    private static final double SPREAD_XZ_SCALE = 1.0;
    private static final double SPREAD_Y_SCALE = 0.7;
    private static final int MIN_DISTINCT_CELLS = 2;

    private static final DensityFunction.NoiseHolder LIVE_NOISE = new DensityFunction.NoiseHolder(NOISE_DATA,
            NormalNoise.create(new LegacyRandomSource(SEED), NOISE_DATA.value()));

    private static final DensityFunction SPREAD =
            bound(DensityFunctions.noise(NOISE_DATA, SPREAD_XZ_SCALE, SPREAD_Y_SCALE));

    private static final DensityFunction SHIFTED_SPREAD = bound(DensityFunctions.shiftedNoise2d(
            DensityFunctions.shiftA(NOISE_DATA), DensityFunctions.shiftB(NOISE_DATA), SPREAD_XZ_SCALE, NOISE_DATA));

    private static final DensityFunction UNSHIFTED_SPREAD = bound(DensityFunctions.shiftedNoise2d(
            DensityFunctions.zero(), DensityFunctions.zero(), SPREAD_XZ_SCALE, NOISE_DATA));

    private static final CuboidAtlas[] ATLASES = {
            CuboidAtlas.of(3, 5, 2, MIN_CHUNK_X, MIN_CHUNK_Z),
            CuboidAtlas.of(16, 24, 40, MIN_CHUNK_X, MIN_CHUNK_Z),
            CuboidAtlas.of(18, 16, 20, MIN_CHUNK_X, MIN_CHUNK_Z)};

    private record Cells(WorldFold fold, DensityFunction spread, CanonicalCellSampler level,
            CanonicalCellSampler type) {
        static Cells on(CuboidAtlas atlas, DensityFunction spread) {
            return new Cells(cuboidFold(atlas), spread,
                    new CanonicalCellSampler(NoiseConstants.AQUIFER_FLUID_LEVEL_CELL_WIDTH_BLOCKS),
                    new CanonicalCellSampler(NoiseConstants.AQUIFER_FLUID_TYPE_CELL_WIDTH_BLOCKS));
        }

        double read(boolean isLevel, int blockX, int blockZ) {
            CanonicalCellSampler sampler = isLevel ? this.level : this.type;
            DensityFunction.FunctionContext cell = new DensityFunction.SinglePointContext(blockX, CELL_Y, blockZ);
            return GenerationFoldContext.withFold(this.fold,
                    () -> sampler.sample(cell, blockX, blockZ, this.spread::compute));
        }
    }

    private static DensityFunction bound(DensityFunction function) {
        return function.mapAll(new DensityFunction.Visitor() {
            @Override
            public DensityFunction apply(DensityFunction input) {
                return input;
            }

            @Override
            public DensityFunction.NoiseHolder visitNoise(DensityFunction.NoiseHolder noise) {
                return LIVE_NOISE;
            }
        });
    }

    @BeforeAll
    static void registerShapes() {
        StartupRegistrations.options();
    }

    @Test
    void bothGridsReadOneValueOverACellAndDifferentOnesOverAFace() {
        for (CuboidAtlas atlas : ATLASES) {
            Cells cells = Cells.on(atlas, SPREAD);
            for (CuboidFace face : atlas.faces()) {
                assertCellsHold(cells, atlas, face, NoiseConstants.AQUIFER_FLUID_LEVEL_CELL_WIDTH_BLOCKS, true);
                assertCellsHold(cells, atlas, face, NoiseConstants.AQUIFER_FLUID_TYPE_CELL_WIDTH_BLOCKS, false);
            }
        }
    }

    @Test
    void aShiftedSpreadReadsUnshiftedOnTheCellGrid() {
        for (CuboidAtlas atlas : ATLASES) {
            Cells shifted = Cells.on(atlas, SHIFTED_SPREAD);
            Cells unshifted = Cells.on(atlas, UNSHIFTED_SPREAD);
            for (CuboidFace face : atlas.faces()) {
                for (int localX = 0; localX < face.widthBlocks(); localX++) {
                    int blockX = face.blockX(localX);
                    int blockZ = face.blockZ(localX % face.depthBlocks());
                    assertEquals(unshifted.read(true, blockX, blockZ), shifted.read(true, blockX, blockZ));
                    assertEquals(unshifted.read(false, blockX, blockZ), shifted.read(false, blockX, blockZ));
                }
            }
        }
    }

    private static void assertCellsHold(Cells cells, CuboidAtlas atlas, CuboidFace face, int vanillaCellWidth,
            boolean isLevel) {
        CuboidCellGrid grid = CuboidCellGrid.of(atlas, vanillaCellWidth);
        int xCellWidth = grid.xCellWidth(face);
        int zCellWidth = grid.zCellWidth(face);
        Set<Double> values = new HashSet<>();
        for (int localX = 0; localX < face.widthBlocks(); localX += xCellWidth) {
            for (int localZ = 0; localZ < face.depthBlocks(); localZ += zCellWidth) {
                double atOrigin = cells.read(isLevel, face.blockX(localX), face.blockZ(localZ));
                double atFarCorner = cells.read(isLevel, face.blockX(localX + xCellWidth - 1),
                        face.blockZ(localZ + zCellWidth - 1));
                assertEquals(atOrigin, atFarCorner, "cell at " + localX + ", " + localZ + " on " + face.side());
                values.add(atOrigin);
            }
        }

        int cellCount = face.widthBlocks() / xCellWidth * (face.depthBlocks() / zCellWidth);
        assertTrue(values.size() >= Math.min(MIN_DISTINCT_CELLS, cellCount),
                values.size() + " values over " + cellCount + " cells of the " + vanillaCellWidth
                        + "-block grid on " + face.side());
    }
}
