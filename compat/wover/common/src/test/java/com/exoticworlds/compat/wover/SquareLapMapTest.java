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

import net.minecraft.core.Direction;

class SquareLapMapTest {
    private static final int DEFAULT_SIZE = 256;

    private static final long SEED = 0x904L;

    private static final int PALETTE = 16;

    private static final LapPicker<Integer> PICKER = new LapPicker<>(
            random -> random.nextInt(PALETTE), (biome, random) -> biome);

    private static SquareLapMap<Integer> map(WorldFold fold, int size, double factor) {
        return new SquareLapMap<>(fold, size, factor, SEED, PICKER);
    }

    private static SquareLapMap<Integer> map(WorldFold fold, int size) {
        return map(fold, size, ClimateScaleCompression.NO_COMPRESSION);
    }

    @Test
    void aTorusNarrowerThanOneSiteReadsTheSameBiomeOneLapAwayOnBothAxes() {
        WorldFold fold = WorldFolds.of(ShapeFixtures.torus(ShapeFixtures.loopedBounds(-64, 64, -64, 64)));
        HexLapMapTest.assertPeriodic(map(fold, DEFAULT_SIZE), fold);
    }

    @Test
    void aTorusOfSeveralSitesReadsTheSameBiomeOneLapAwayOnBothAxes() {
        WorldFold fold = WorldFolds.of(ShapeFixtures.torus(ShapeFixtures.loopedBounds(-256, 256, -256, 256)));
        HexLapMapTest.assertPeriodic(map(fold, 64), fold);
    }

    @Test
    void aTorusOfUnequalSidesStillRepeats() {
        WorldFold fold = WorldFolds.of(ShapeFixtures.torus(ShapeFixtures.loopedBounds(-150, 150, -82, 82)));
        HexLapMapTest.assertPeriodic(map(fold, 64), fold);
    }

    @Test
    void aSkewedNetherRepeatsAlongBothLatticeVectors() {
        WorldFold fold = WorldFolds.of(FlatShape.latticeTorus(ShapeFixtures.loopedBounds(-150, 150, -82, 82), 37));
        HexLapMapTest.assertPeriodic(map(fold, 64), fold);
    }

    @Test
    void aCylinderRepeatsOnItsLoopedAxisAndKeepsTheOtherOpen() {
        WorldFold cylinder = WorldFolds.of(ShapeFixtures.cylinder(WorldLoopBounds.ofWidth(Direction.Axis.X, 256)));
        SquareLapMap<Integer> map = map(cylinder, DEFAULT_SIZE);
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
        SquareLapMap<Integer> cuboid = map(MapFolds.cuboid(2, 3, 2), DEFAULT_SIZE);
        SquareLapMap<Integer> open = map(WorldFolds.NOOP, DEFAULT_SIZE);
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
        int[] sizes = {DEFAULT_SIZE, 64, 1024};
        for (int widthChunks : widthsChunks) {
            WorldFold fold = WorldFolds.of(ShapeFixtures.torus(WorldLoopBounds.ofWidth(widthChunks)));
            for (int size : sizes) {
                double site = SquareLapMap.siteBlocks(size);
                HexLapMapTest.assertGrid(map(fold, size), site, site, 1);
            }
        }
    }

    @Test
    void theCompactBiomesFactorShrinksTheSiteOnBothAxes() {
        double[] factors = {2.0, 4.0, 1.56};
        WorldFold torus = WorldFolds.of(ShapeFixtures.torus(WorldLoopBounds.ofWidth(256)));
        for (double factor : factors) {
            double site = SquareLapMap.siteBlocks(DEFAULT_SIZE / factor);
            HexLapMapTest.assertGrid(map(torus, DEFAULT_SIZE, factor), site, site, 1);
        }
    }

    @Test
    void theSameFoldAndSeedLayTheSameMap() {
        WorldFold fold = WorldFolds.of(ShapeFixtures.torus(ShapeFixtures.loopedBounds(-80, 80, -80, 80)));
        SquareLapMap<Integer> first = map(fold, DEFAULT_SIZE);
        SquareLapMap<Integer> second = map(fold, DEFAULT_SIZE);
        for (int x = -1280; x < 1280; x += 23) {
            for (int z = -1280; z < 1280; z += 29) {
                assertEquals(first.biomeAt(x, z), second.biomeAt(x, z), "x " + x + " z " + z);
            }
        }
    }
}
