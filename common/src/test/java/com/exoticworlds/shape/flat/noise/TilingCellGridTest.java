package com.exoticworlds.shape.flat.noise;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import com.exoticworlds.shape.flat.model.FlatShape;
import com.exoticworlds.shape.flat.model.ShapeFixtures;
import com.exoticworlds.core.option.ShapeOptions;
import com.exoticworlds.shape.flat.model.WorldLoopBounds;
import com.exoticworlds.shape.flat.model.WorldLoopBounds.AxisBounds;
import com.exoticworlds.engine.noise.NoiseConstants;
import com.exoticworlds.shape.WorldLoopPresets;
import com.exoticworlds.shape.flat.fold.DeckGroupFold;
import com.exoticworlds.shape.flat.fold.PeriodicFold;
import com.exoticworlds.shape.flat.fold.PeriodicFolds;
import com.exoticworlds.shape.flat.fold.TranslationLattice;
import com.exoticworlds.shape.flat.fold.WrapDomain;

class TilingCellGridTest {
    private static final int TYPE_CELL_WIDTH_BLOCKS = NoiseConstants.AQUIFER_FLUID_TYPE_CELL_WIDTH_BLOCKS;
    private static final int LEVEL_CELL_WIDTH_BLOCKS = NoiseConstants.AQUIFER_FLUID_LEVEL_CELL_WIDTH_BLOCKS;

    private static final int SWEEP_MIN_CHUNKS = 16;
    private static final int SWEEP_MAX_CHUNKS = 2000;

    private static final int[] PERIODICITY_CHUNK_WIDTHS = {16, 17, 18, 19, 20, 32, 36, 101, 582};

    // Coprime with both vanilla cell widths, so a sweep of it lands on every residue of either grid.
    private static final int PERIODICITY_STEP = 7;

    private static TilingCellGrid grid(int widthChunks, int vanillaCellWidthBlocks) {
        return TilingCellGrid.of(torus(widthChunks).getBlockLattice(), vanillaCellWidthBlocks);
    }

    private static PeriodicFold torus(int widthChunks) {
        return PeriodicFolds.of(ShapeFixtures.torus(WorldLoopBounds.ofWidth(widthChunks)));
    }

    @Nested
    class VanillaWidthKept {
        @Test
        void everyPresetKeepsBothVanillaCellWidths() {
            for (WorldLoopPresets preset : WorldLoopPresets.values()) {
                for (int widthChunks : new int[] {
                        preset.getWidthChunks(),
                        preset.getWidthChunks() / preset.getNetherScale(),
                        preset.getEndWidthChunks()}) {
                    String world = preset.getId() + " at " + widthChunks + " chunks";
                    assertEquals(TYPE_CELL_WIDTH_BLOCKS, grid(widthChunks, TYPE_CELL_WIDTH_BLOCKS).xCellWidthBlocks(), world);
                    assertEquals(LEVEL_CELL_WIDTH_BLOCKS, grid(widthChunks, LEVEL_CELL_WIDTH_BLOCKS).xCellWidthBlocks(), world);
                }
            }
        }

        @Test
        void everyWidthOfWholeFourChunksKeepsTheSixtyFourBlockGrid() {
            for (int widthChunks = SWEEP_MIN_CHUNKS; widthChunks <= SWEEP_MAX_CHUNKS; widthChunks += 4) {
                assertEquals(TYPE_CELL_WIDTH_BLOCKS, grid(widthChunks, TYPE_CELL_WIDTH_BLOCKS).xCellWidthBlocks(),
                        "in a " + widthChunks + "-chunk world");
            }
        }

        @Test
        void everyWidthKeepsTheSixteenBlockGrid() {
            for (int widthChunks = SWEEP_MIN_CHUNKS; widthChunks <= SWEEP_MAX_CHUNKS; widthChunks++) {
                assertEquals(LEVEL_CELL_WIDTH_BLOCKS, grid(widthChunks, LEVEL_CELL_WIDTH_BLOCKS).xCellWidthBlocks(),
                        "in a " + widthChunks + "-chunk world");
            }
        }

        @Test
        void anUnboundedAxisKeepsTheVanillaCellWidth() {
            PeriodicFold fold = PeriodicFolds.of(ShapeFixtures.cylinder(
                    new WorldLoopBounds(new AxisBounds.Looped(-9, 9), AxisBounds.Unbounded.INSTANCE)));
            TilingCellGrid grid = TilingCellGrid.of(fold.getBlockLattice(), TYPE_CELL_WIDTH_BLOCKS);

            assertEquals(72, grid.xCellWidthBlocks());
            assertEquals(TYPE_CELL_WIDTH_BLOCKS, grid.zCellWidthBlocks());
        }
    }

    @Nested
    class NearestDivisor {
        @Test
        void eighteenChunksLandsOnSeventyTwoBlocks() {
            assertEquals(72, grid(18, TYPE_CELL_WIDTH_BLOCKS).xCellWidthBlocks());
        }

        @Test
        void aPrimeMultipleOfAChunkTakesTheNearestDivisorItHas() {
            assertEquals(101, grid(101, TYPE_CELL_WIDTH_BLOCKS).xCellWidthBlocks());
        }

        @Test
        void anExactTieTakesTheFinerGrid() {
            assertEquals(48, grid(582, TYPE_CELL_WIDTH_BLOCKS).xCellWidthBlocks());
        }

        @Test
        void theCellWidthDividesTheAxisWidthOnEveryWidth() {
            for (int widthChunks = SWEEP_MIN_CHUNKS; widthChunks <= SWEEP_MAX_CHUNKS; widthChunks++) {
                int widthBlocks = widthChunks * 16;
                assertEquals(0, widthBlocks % grid(widthChunks, TYPE_CELL_WIDTH_BLOCKS).xCellWidthBlocks(),
                        "in a " + widthChunks + "-chunk world");
            }
        }

        @Test
        void eachAxisTakesItsOwnWidth() {
            PeriodicFold fold = PeriodicFolds.of(ShapeFixtures.torus(
                    new WorldLoopBounds(new AxisBounds.Looped(-9, 9), new AxisBounds.Looped(-16, 16))));
            TilingCellGrid grid = TilingCellGrid.of(fold.getBlockLattice(), TYPE_CELL_WIDTH_BLOCKS);

            assertEquals(72, grid.xCellWidthBlocks());
            assertEquals(TYPE_CELL_WIDTH_BLOCKS, grid.zCellWidthBlocks());
        }
    }

    @Nested
    class Periodicity {
        @Test
        void theCellOriginIsTheSameAWorldWidthAway() {
            for (int widthChunks : PERIODICITY_CHUNK_WIDTHS) {
                assertPeriodic(widthChunks, TYPE_CELL_WIDTH_BLOCKS);
                assertPeriodic(widthChunks, LEVEL_CELL_WIDTH_BLOCKS);
            }
        }

        @Test
        void theVanillaCellWidthIsNotPeriodicOnEighteenChunks() {
            PeriodicFold fold = torus(18);
            WrapDomain domain = fold.getBlockLattice().getX();
            int widthBlocks = domain.domainLength;
            boolean differs = false;

            for (int x = domain.lowerBound; x < domain.upperBound && !differs; x++) {
                differs = vanillaCellOrigin(domain, x) != vanillaCellOrigin(domain, x + widthBlocks);
            }

            assertTrue(differs, "the 64-block grid must break a lap away, or the periodicity test cannot go red");
        }

        private void assertPeriodic(int widthChunks, int vanillaCellWidthBlocks) {
            PeriodicFold fold = torus(widthChunks);
            TilingCellGrid grid = TilingCellGrid.of(fold.getBlockLattice(), vanillaCellWidthBlocks);
            WrapDomain domain = fold.getBlockLattice().getX();
            int widthBlocks = domain.domainLength;

            for (int x = domain.lowerBound - widthBlocks; x < domain.upperBound + widthBlocks; x += PERIODICITY_STEP) {
                String at = "at x=" + x + " in a " + widthChunks + "-chunk world on a "
                        + vanillaCellWidthBlocks + "-block vanilla grid";
                assertEquals(domain.fold(grid.cellOriginX(x, x)), domain.fold(grid.cellOriginX(x + widthBlocks, x)), at);
                assertEquals(domain.fold(grid.cellOriginZ(x)), domain.fold(grid.cellOriginZ(x + widthBlocks)), at);
            }
        }

        private int vanillaCellOrigin(WrapDomain domain, int blockCoord) {
            return domain.fold(Math.floorDiv(blockCoord, TYPE_CELL_WIDTH_BLOCKS) * TYPE_CELL_WIDTH_BLOCKS);
        }
    }

    @Nested
    class SkewedLattice {
        private static final int[] SKEW_CHUNKS = {1, 3, -5, 8};

        @Test
        void anOddChunkSkewKeepsBothVanillaCellWidths() {
            for (int skewChunks : SKEW_CHUNKS) {
                TranslationLattice lattice = skewed(skewChunks).getBlockLattice();
                assertEquals(TYPE_CELL_WIDTH_BLOCKS, TilingCellGrid.of(lattice, TYPE_CELL_WIDTH_BLOCKS).xCellWidthBlocks());
                assertEquals(LEVEL_CELL_WIDTH_BLOCKS, TilingCellGrid.of(lattice, LEVEL_CELL_WIDTH_BLOCKS).xCellWidthBlocks());
            }
        }

        @Test
        void aCellAndItsDeckCopyFoldOntoOneOrigin() {
            for (int skewChunks : SKEW_CHUNKS) {
                PeriodicFold fold = skewed(skewChunks);
                TranslationLattice lattice = fold.getBlockLattice();
                int widthBlocks = lattice.getX().domainLength;
                int heightBlocks = lattice.getZ().domainLength;
                int skewBlocks = lattice.getSkew();
                for (int vanillaCellWidthBlocks : new int[] {TYPE_CELL_WIDTH_BLOCKS, LEVEL_CELL_WIDTH_BLOCKS}) {
                    TilingCellGrid grid = TilingCellGrid.of(fold.getBlockLattice(), vanillaCellWidthBlocks);
                    for (int x = lattice.getX().lowerBound - widthBlocks; x < lattice.getX().upperBound; x += PERIODICITY_STEP) {
                        for (int z = lattice.getZ().lowerBound - heightBlocks; z < lattice.getZ().upperBound;
                                z += PERIODICITY_STEP * 5) {
                            String at = "at " + x + ", " + z + " under a " + skewChunks + "-chunk skew on a "
                                    + vanillaCellWidthBlocks + "-block vanilla grid";
                            assertSameFoldedOrigin(lattice, grid, x, z, x + widthBlocks, z, at);
                            assertSameFoldedOrigin(lattice, grid, x, z, x + skewBlocks, z + heightBlocks, at);
                        }
                    }
                }
            }
        }

        private void assertSameFoldedOrigin(TranslationLattice lattice, TilingCellGrid grid, int x, int z,
                int copyX, int copyZ, String at) {
            int originX = grid.cellOriginX(x, z);
            int originZ = grid.cellOriginZ(z);
            int copyOriginX = grid.cellOriginX(copyX, copyZ);
            int copyOriginZ = grid.cellOriginZ(copyZ);
            assertEquals(lattice.foldX(originX, originZ), lattice.foldX(copyOriginX, copyOriginZ), at);
            assertEquals(lattice.foldZ(originZ), lattice.foldZ(copyOriginZ), at);
        }

        private PeriodicFold skewed(int skewChunks) {
            return new DeckGroupFold(FlatShape.latticeTorus(WorldLoopBounds.ofWidth(32), skewChunks),
                    ShapeOptions.DEFAULT);
        }
    }
}
