package com.exoticworlds.compat.wover;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.exoticworlds.compat.map.MapFolds;
import com.exoticworlds.shape.flat.model.FlatShape;
import com.exoticworlds.shape.flat.model.ShapeFixtures;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.fold.WorldFolds;
import com.exoticworlds.shape.flat.model.WorldLoopBounds;
import com.exoticworlds.engine.noise.ClimateScaleCompression;
import com.exoticworlds.shape.flat.fold.PeriodicFold;
import com.exoticworlds.shape.flat.fold.TranslationLattice;
import com.exoticworlds.shape.flat.fold.WrapDomain;

import net.minecraft.core.Direction;

class HexLapMapTest {
    private static final float DEFAULT_SCALE = 32.0F;

    private static final double FACTOR = 4.0;

    private static final int SEED = 0x900;

    private static final int PALETTE = 16;

    private static final int MIN_STRIDE_BLOCKS = 3;

    private static final int SAMPLES_PER_LAP = 256;

    private static final int SEAM_STRIP_BLOCKS = 96;

    private static final int MIN_LOOPED_CELLS = 2;

    private static final double EPSILON = 1.0E-9;

    private static final LapPicker<Integer> PICKER = new LapPicker<>(
            random -> random.nextInt(PALETTE), (biome, random) -> biome);

    private static HexLapMap<Integer> map(WorldFold fold, float scale) {
        return map(fold, scale, ClimateScaleCompression.NO_COMPRESSION);
    }

    private static HexLapMap<Integer> map(WorldFold fold, float scale, double factor) {
        return new HexLapMap<>(fold, scale, factor, SEED, PICKER);
    }

    @Test
    void aTorusNarrowerThanOneSiteReadsTheSameBiomeOneLapAwayOnBothAxes() {
        assertPeriodic(WorldFolds.of(ShapeFixtures.torus(ShapeFixtures.loopedBounds(-8, 8, -8, 8))), DEFAULT_SCALE);
    }

    @Test
    void aTorusOfSeveralSitesReadsTheSameBiomeOneLapAwayOnBothAxes() {
        assertPeriodic(WorldFolds.of(ShapeFixtures.torus(ShapeFixtures.loopedBounds(-128, 128, -128, 128))),
                DEFAULT_SCALE);
    }

    @Test
    void aTorusOfUnequalSidesStillRepeats() {
        assertPeriodic(WorldFolds.of(ShapeFixtures.torus(ShapeFixtures.loopedBounds(-75, 75, -41, 41))), DEFAULT_SCALE);
    }

    @Test
    void aSkewedNetherRepeatsAlongBothLatticeVectors() {
        assertPeriodic(WorldFolds.of(FlatShape.latticeTorus(ShapeFixtures.loopedBounds(-75, 75, -41, 41), 23)),
                DEFAULT_SCALE);
    }

    @Test
    void aCylinderRepeatsOnItsLoopedAxisAndKeepsTheOtherOpen() {
        WorldFold cylinder = WorldFolds.of(ShapeFixtures.cylinder(WorldLoopBounds.ofWidth(Direction.Axis.X, 256)));
        HexLapMap<Integer> map = map(cylinder, DEFAULT_SCALE);
        int lapBlocks = PeriodicFold.require(cylinder).getBlockLattice().getX().domainLength;
        Set<Integer> seen = new HashSet<>();
        for (int z = -16384; z < 16384; z += 97) {
            for (int x = -2 * lapBlocks; x < 2 * lapBlocks; x += 101) {
                int biome = map.biomeAt(x, z);
                seen.add(biome);
                assertEquals(biome, map.biomeAt(x + lapBlocks, z), "x " + x + " z " + z);
            }
        }

        assertFalse(map.getAxis(Direction.Axis.Z).isLooped(), "the open axis was given a lap");
        assertTrue(seen.size() > 1, "the map laid one biome over the whole cylinder: " + seen);
    }

    @Test
    void aCuboidReadsTheMapOfAWorldThatDoesNotLoop() {
        HexLapMap<Integer> cuboid = map(MapFolds.cuboid(2, 3, 2), DEFAULT_SCALE);
        HexLapMap<Integer> open = map(WorldFolds.NOOP, DEFAULT_SCALE);
        Set<Integer> seen = new HashSet<>();
        for (int x = -4096; x < 4096; x += 173) {
            for (int z = -4096; z < 4096; z += 179) {
                int biome = open.biomeAt(x, z);
                seen.add(biome);
                assertEquals(biome, cuboid.biomeAt(x, z), "x " + x + " z " + z);
            }
        }

        assertTrue(seen.size() > 1, "the map laid one biome over the whole window: " + seen);
    }

    @Test
    void aGridKeepsItsSiteOrShrinksItOnlyToFitAWholeCount() {
        int[] widthsChunks = {1, 3, 16, 41, 75, 128, 256, 1875};
        float[] scales = {DEFAULT_SCALE, 4.0F, 128.0F};
        for (int widthChunks : widthsChunks) {
            WorldFold fold = WorldFolds.of(ShapeFixtures.torus(WorldLoopBounds.ofWidth(widthChunks)));
            for (float scale : scales) {
                double site = HexLapMap.siteBlocks(scale);
                assertGrid(map(fold, scale), site, site * HexLapMap.ROW_HEIGHT, 2);
            }
        }
    }

    @Test
    void theCompactBiomesFactorShrinksTheSiteOnBothAxes() {
        double[] factors = {2.0, 4.0, 1.56};
        WorldFold torus = WorldFolds.of(ShapeFixtures.torus(WorldLoopBounds.ofWidth(256)));
        for (double factor : factors) {
            double site = HexLapMap.siteBlocks(DEFAULT_SCALE / factor);
            assertGrid(map(torus, DEFAULT_SCALE, factor), site, site * HexLapMap.ROW_HEIGHT, 2);
        }

        WorldFold cylinder = WorldFolds.of(ShapeFixtures.cylinder(WorldLoopBounds.ofWidth(Direction.Axis.X, 256)));
        HexLapMap<Integer> compact = map(cylinder, DEFAULT_SCALE, FACTOR);
        double site = HexLapMap.siteBlocks(DEFAULT_SCALE / FACTOR);
        LapAxis x = compact.getAxis(Direction.Axis.X);
        assertEquals(site * HexLapMap.ROW_HEIGHT * x.cellBlocks() / site,
                compact.getAxis(Direction.Axis.Z).cellBlocks(), EPSILON,
                "the cylinder's open axis did not take the looped axis's shrink");
        assertPeriodic(cylinder, DEFAULT_SCALE, FACTOR);
    }

    @Test
    void theSameFoldAndSeedLayTheSameMap() {
        WorldFold fold = WorldFolds.of(ShapeFixtures.torus(ShapeFixtures.loopedBounds(-40, 40, -40, 40)));
        HexLapMap<Integer> first = map(fold, DEFAULT_SCALE);
        HexLapMap<Integer> second = map(fold, DEFAULT_SCALE);
        Set<Integer> seen = new HashSet<>();
        for (int x = -640; x < 640; x += 11) {
            for (int z = -640; z < 640; z += 13) {
                int biome = first.biomeAt(x, z);
                seen.add(biome);
                assertEquals(biome, second.biomeAt(x, z), "x " + x + " z " + z);
            }
        }

        assertTrue(seen.size() > 1, "the map laid one biome over the whole lap: " + seen);
    }

    static void assertGrid(LapMap<?> map, double xSiteBlocks, double zSiteBlocks, int zCountStep) {
        LapAxis x = map.getAxis(Direction.Axis.X);
        LapAxis z = map.getAxis(Direction.Axis.Z);
        assertEquals(x.cellBlocks() / xSiteBlocks, z.cellBlocks() / zSiteBlocks, EPSILON,
                "the axes were shrunk by different factors");
        assertTrue(x.cellBlocks() <= xSiteBlocks + EPSILON, "the site grew past its own size");
        boolean isBinding = !x.isLooped() && !z.isLooped();
        for (LapAxis axis : new LapAxis[] {x, z}) {
            if (!axis.isLooped()) {
                continue;
            }

            assertTrue(axis.cells() >= MIN_LOOPED_CELLS, axis.cells() + " sites on a lap");
            assertTrue(axis.latticeBlocks() <= axis.cellBlocks() + EPSILON,
                    "a site of " + axis.latticeBlocks() + " blocks is wider than the shrunk " + axis.cellBlocks());
            int step = axis == z ? zCountStep : 1;
            int fewer = axis.cells() - step;
            double own = axis == x ? xSiteBlocks : zSiteBlocks;
            isBinding |= Math.abs(axis.latticeBlocks() - axis.cellBlocks()) < EPSILON
                    && (fewer < MIN_LOOPED_CELLS || axis.blocks().domainLength / (double) fewer > own);
        }

        assertTrue(isBinding, "no looped axis needed the shrink the grid took: x " + x + ", z " + z);
    }

    private static void assertPeriodic(WorldFold fold, float scale) {
        assertPeriodic(fold, scale, ClimateScaleCompression.NO_COMPRESSION);
    }

    private static void assertPeriodic(WorldFold fold, float scale, double factor) {
        assertPeriodic(map(fold, scale, factor), fold);
    }

    static void assertPeriodic(LapMap<Integer> map, WorldFold fold) {
        TranslationLattice lattice = PeriodicFold.require(fold).getBlockLattice();
        WrapDomain xDomain = lattice.getX();
        WrapDomain zDomain = lattice.getZ();
        int xLapBlocks = xDomain.domainLength;
        int zLapBlocks = zDomain.domainLength;
        int skewBlocks = lattice.getSkew();
        int xStrideBlocks = Math.max(MIN_STRIDE_BLOCKS, xLapBlocks / SAMPLES_PER_LAP);
        int zStrideBlocks = Math.max(MIN_STRIDE_BLOCKS, zLapBlocks / SAMPLES_PER_LAP);
        Set<Integer> seen = new HashSet<>();
        for (int x = xDomain.lowerBound - SEAM_STRIP_BLOCKS; x < xDomain.upperBound; x += xStrideBlocks) {
            for (int z = zDomain.lowerBound - SEAM_STRIP_BLOCKS; z < zDomain.upperBound; z += zStrideBlocks) {
                int biome = map.biomeAt(x, z);
                seen.add(biome);
                assertEquals(biome, map.biomeAt(x + xLapBlocks, z), "x " + x + " z " + z + " one lap away on X");
                assertEquals(biome, map.biomeAt(x + skewBlocks, z + zLapBlocks),
                        "x " + x + " z " + z + " one lap away on Z");
            }
        }

        assertTrue(seen.size() > 1, "the map laid one biome over the whole lap: " + seen);
    }
}
