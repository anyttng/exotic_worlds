package com.exoticworlds.compat.reterraforged;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import com.exoticworlds.compat.worldgen.terraforged.RtfLap;
import com.exoticworlds.shape.flat.model.FlatShape;
import com.exoticworlds.shape.flat.model.ShapeFixtures;
import com.exoticworlds.shape.flat.model.WorldLoopBounds.AxisBounds;
import com.exoticworlds.shape.flat.model.WorldLoopBounds;
import com.exoticworlds.shape.flat.fold.PeriodicFold;
import com.exoticworlds.shape.flat.fold.PeriodicFolds;
import com.exoticworlds.shape.flat.fold.TranslationLattice;
import com.exoticworlds.shape.flat.fold.WrapDomain;

import net.minecraft.core.Direction;
import raccoonman.reterraforged.world.worldgen.noise.NoiseUtil;
import raccoonman.reterraforged.world.worldgen.noise.module.Noise;
import raccoonman.reterraforged.world.worldgen.noise.module.Noises;

// Every lattice input is moved by whole laps before use, so a value and its copy one lap away agree by construction;
// what closing the lattice buys is the seam joining like any other step, and that is what is measured.
class RtfLapClosureTest {
    private static final int NARROW_CHUNKS = 16;

    private static final int WIDE_CHUNKS = 256;

    private static final int SEED = 1337;

    private static final int FEATURE_SCALE = 1500;

    private static final int CELL_SCALE = 700;

    private static final int OCTAVES = 4;

    private static final float LACUNARITY = 2.2F;

    private static final int LINES = 64;

    private static final int STRIP = 16;

    private static final float STEP_FACTOR = 4.0F;

    private static final float STEP_SLACK = 1.0E-5F;

    private static final int CELLS_PAST_LAP = 3;

    private static final int CELL_ROW = 5;

    private static final int SKEW_CHUNKS = 5;

    private static final int SKEW_CELL_SCALE = 97;

    private static final int FRAME_SEAM = 0;

    private static final String WORLDGEN = "raccoonman.reterraforged.world.worldgen.";

    private static final String[] TARGETS = {
            WORLDGEN + "noise.NoiseUtil",
            WORLDGEN + "noise.module.Perlin",
            WORLDGEN + "noise.module.Perlin2",
            WORLDGEN + "noise.module.PerlinRidge",
            WORLDGEN + "noise.module.Billow",
            WORLDGEN + "noise.module.Cubic",
            WORLDGEN + "noise.module.Simplex",
            WORLDGEN + "noise.module.Simplex2",
            WORLDGEN + "noise.module.SimplexRidge",
            WORLDGEN + "noise.module.White",
            WORLDGEN + "noise.module.Sin",
            WORLDGEN + "noise.module.LegacyTemperature",
            WORLDGEN + "noise.module.Worley",
            WORLDGEN + "noise.module.WorleyEdge",
            WORLDGEN + "noise.module.Erosion",
            WORLDGEN + "noise.module.Frequency",
            WORLDGEN + "noise.module.Warp",
            WORLDGEN + "cell.heightmap.Heightmap",
            WORLDGEN + "cell.continent.advanced.AbstractContinent",
            WORLDGEN + "cell.continent.advanced.AdvancedContinentGenerator",
            WORLDGEN + "cell.continent.uplift.UpliftContinentGenerator",
            WORLDGEN + "cell.continent.simple.ContinentGenerator",
            WORLDGEN + "cell.continent.simple.SingleContinentGenerator",
            WORLDGEN + "cell.continent.simple.SimpleRiverGenerator",
            WORLDGEN + "cell.terrain.region.RegionModule",
            WORLDGEN + "cell.climate.ClimateModule",
            WORLDGEN + "cell.terrain.populator.ArchipelagoPopulator",
            WORLDGEN + "cell.rivermap.Rivermap",
            WORLDGEN + "densityfunction.CellSampler",
            WORLDGEN + "densityfunction.CellSampler$CacheChunk",
            WORLDGEN + "densityfunction.NoiseFunction",
            WORLDGEN + "surface.rule.StrataRule$Source",
            WORLDGEN + "feature.placement.poisson.FastPoisson",
            "net.minecraft.server.level.ChunkMap"};

    private static final Map<String, Noise> CONTINUOUS = Map.ofEntries(
            Map.entry("perlin", Noises.perlin(SEED, FEATURE_SCALE, OCTAVES, LACUNARITY)),
            Map.entry("perlin2", Noises.perlin2(SEED, FEATURE_SCALE, OCTAVES, LACUNARITY)),
            Map.entry("perlinRidge", Noises.perlinRidge(SEED, FEATURE_SCALE, OCTAVES, LACUNARITY)),
            Map.entry("billow", Noises.billow(SEED, FEATURE_SCALE, OCTAVES, LACUNARITY)),
            Map.entry("simplex", Noises.simplex(SEED, FEATURE_SCALE, OCTAVES, LACUNARITY)),
            Map.entry("simplex2", Noises.simplex2(SEED, FEATURE_SCALE, OCTAVES, LACUNARITY)),
            Map.entry("simplexRidge", Noises.simplexRidge(SEED, FEATURE_SCALE, OCTAVES, LACUNARITY)),
            Map.entry("cubic", Noises.cubic(SEED, FEATURE_SCALE, OCTAVES, LACUNARITY)),
            Map.entry("worleyEdge", Noises.worleyEdge(SEED, CELL_SCALE)),
            Map.entry("frequency", Noises.frequency(Noises.perlin(SEED, FEATURE_SCALE, OCTAVES), 0.5F, 1.0F)),
            Map.entry("warp", Noises.warpPerlin(Noises.simplex(SEED, FEATURE_SCALE, 2), SEED, CELL_SCALE, 2,
                    CELL_SCALE)));

    @BeforeAll
    static void activate() {
        RtfLap.activate();
    }

    @Test
    void everyContinuousNoiseJoinsAcrossTheSeamOfANarrowTorus() {
        assertJoined(torus(NARROW_CHUNKS));
    }

    @Test
    void everyContinuousNoiseJoinsAcrossTheSeamOfAWideTorus() {
        assertJoined(torus(WIDE_CHUNKS));
    }

    @Test
    void everyContinuousNoiseJoinsAcrossTheSeamsOfASkewedTorus() {
        assertJoined(skewed(NARROW_CHUNKS));
        assertJoined(skewed(WIDE_CHUNKS));
    }

    @Test
    void everyContinuousNoiseJoinsAcrossTheSeamOfACylinder() {
        assertJoined(cylinder(NARROW_CHUNKS));
        assertJoined(cylinder(WIDE_CHUNKS));
    }

    // The control: with no lap bound ReTerraForged's own lattice runs, and its seam is a cut the measure must see.
    @Test
    void theSeamJumpsWhereNoLapIsBound() {
        PeriodicFold fold = torus(NARROW_CHUNKS);
        Noise noise = CONTINUOUS.get("perlin");
        int seam = fold.getBlockLattice().getX().lowerBound;
        int span = fold.getBlockLattice().getX().domainLength;
        int jumps = 0;
        for (int line = 0; line < LINES; line++) {
            float cross = seam + line * span / (float) LINES;
            float before = noise.compute(seam + span - 1, cross, 0);
            float after = noise.compute(seam, cross, 0);
            float beside = Math.abs(noise.compute(seam + 1, cross, 0) - after);
            if (Math.abs(after - before) > STEP_FACTOR * beside + STEP_SLACK) {
                jumps++;
            }
        }

        assertTrue(jumps > LINES / 2, "the unclosed seam jumped on " + jumps + " of " + LINES + " lines");
    }

    @Test
    void aLatticeCellOneLapOnHashesAsTheCellItCopies() {
        try (RtfLap.Frame.Scope lap = RtfLap.getFrame().bind(torus(NARROW_CHUNKS));
                RtfLap.Frame.Scope lattice = RtfLap.getFrame().octave(1.0 / CELL_SCALE)) {
            int cells = RtfLap.getFrame().cells(Direction.Axis.X, 1.0 / CELL_SCALE);
            assertTrue(cells > 0, "the lattice has a period on the lap");
            assertEquals(NoiseUtil.valCoord2D(SEED, CELLS_PAST_LAP, CELL_ROW),
                    NoiseUtil.valCoord2D(SEED, cells + CELLS_PAST_LAP, CELL_ROW));
            assertEquals(NoiseUtil.cell(SEED, CELLS_PAST_LAP, CELL_ROW),
                    NoiseUtil.cell(SEED, CELLS_PAST_LAP - cells, CELL_ROW));
        }
    }

    @Test
    void aLatticeCellOneZLapOnHashesAsTheCellItCopies() {
        try (RtfLap.Frame.Scope lap = RtfLap.getFrame().bind(skewed(NARROW_CHUNKS));
                RtfLap.Frame.Scope lattice = RtfLap.getFrame().octave(1.0 / SKEW_CELL_SCALE)) {
            RtfLap.Frame frame = RtfLap.getFrame();
            int skewCells = (int) Math.round(frame.getSkew() * frame.getXScale());
            int rows = frame.cells(Direction.Axis.Z, 1.0 / SKEW_CELL_SCALE);
            assertTrue(Math.floorMod(skewCells, frame.cells(Direction.Axis.X, 1.0 / SKEW_CELL_SCALE)) != 0, "the skew moves the lattice by whole cells");
            assertEquals(NoiseUtil.valCoord2D(SEED, CELLS_PAST_LAP, CELL_ROW),
                    NoiseUtil.valCoord2D(SEED, CELLS_PAST_LAP + skewCells, CELL_ROW + rows));
            assertEquals(NoiseUtil.cell(SEED, CELLS_PAST_LAP, CELL_ROW),
                    NoiseUtil.cell(SEED, CELLS_PAST_LAP - skewCells, CELL_ROW - rows));
        }
    }

    // A mixin applies when its target loads, and a refused injector throws then; loading every target here finds it
    // in the suite rather than at server boot.
    @Test
    void everyTargetTakesItsMixins() throws ClassNotFoundException {
        ClassLoader loader = RtfLapClosureTest.class.getClassLoader();
        for (String target : TARGETS) {
            Class.forName(target, true, loader);
        }
    }

    @Test
    void theFrameIsLeftAsItWasFound() {
        RtfLap.Frame frame = RtfLap.getFrame();
        try (RtfLap.Frame.Scope lap = frame.bind(torus(NARROW_CHUNKS))) {
            CONTINUOUS.get("frequency").compute(0.0F, 0.0F, 0);
        }

        assertEquals(RtfLap.OPEN, frame.lap(Direction.Axis.X));
        assertFalse(frame.isBound());
    }

    private static void assertJoined(PeriodicFold fold) {
        try (RtfLap.Frame.Scope lap = RtfLap.getFrame().bind(fold)) {
            for (Map.Entry<String, Noise> entry : CONTINUOUS.entrySet()) {
                boolean isVarying = false;
                for (Direction.Axis axis : new Direction.Axis[] {Direction.Axis.X, Direction.Axis.Z}) {
                    WrapDomain domain = domain(fold, axis);
                    if (!domain.isLooped()) {
                        continue;
                    }

                    for (int join : new int[] {domain.lowerBound + domain.domainLength, FRAME_SEAM}) {
                        isVarying |= assertJoinedAlong(fold, axis, join, entry.getKey(), entry.getValue());
                    }
                }

                assertTrue(isVarying, entry.getKey() + " never changes beside the seam");
            }
        }
    }

    private static boolean assertJoinedAlong(PeriodicFold fold, Direction.Axis axis, int join, String name,
            Noise noise) {
        Direction.Axis crossAxis = axis == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X;
        TranslationLattice lattice = fold.getBlockLattice();
        int span = domain(fold, axis).domainLength;
        boolean isCrossLooped = domain(fold, crossAxis).isLooped();
        int crossMin = isCrossLooped ? domain(fold, crossAxis).lowerBound : -span / 2;
        int crossSpan = isCrossLooped ? domain(fold, crossAxis).domainLength : span;
        boolean isVarying = false;
        float[] values = new float[2 * STRIP + 1];
        for (int line = 0; line < LINES; line++) {
            int cross = crossMin + line * crossSpan / LINES;
            for (int i = 0; i <= 2 * STRIP; i++) {
                int along = join - STRIP + i;
                int x = axis == Direction.Axis.X ? along : cross;
                int z = axis == Direction.Axis.X ? cross : along;
                values[i] = noise.compute(lattice.foldX(x, z), lattice.foldZ(z), 0);
            }

            float seamStep = Math.abs(values[STRIP] - values[STRIP - 1]);
            float besideStep = 0.0F;
            for (int i = 0; i < 2 * STRIP; i++) {
                if (i != STRIP - 1) {
                    besideStep = Math.max(besideStep, Math.abs(values[i + 1] - values[i]));
                }
            }

            isVarying |= besideStep > 0.0F;
            assertTrue(seamStep <= STEP_FACTOR * besideStep + STEP_SLACK, name + " jumps across " + join + " on "
                    + axis + " at " + cross + ": " + seamStep + " against " + besideStep + " beside it");
        }

        return isVarying;
    }

    private static WrapDomain domain(PeriodicFold fold, Direction.Axis axis) {
        return axis == Direction.Axis.X ? fold.getBlockLattice().getX() : fold.getBlockLattice().getZ();
    }

    private static PeriodicFold skewed(int chunks) {
        return PeriodicFolds.of(
                new FlatShape(ShapeFixtures.loopedBounds(-chunks, chunks, -chunks, chunks), SKEW_CHUNKS, null));
    }

    private static PeriodicFold torus(int chunks) {
        return PeriodicFolds.of(ShapeFixtures.torus(ShapeFixtures.loopedBounds(-chunks, chunks, -chunks, chunks)));
    }

    private static PeriodicFold cylinder(int chunks) {
        return PeriodicFolds.of(ShapeFixtures.cylinder(new WorldLoopBounds(new AxisBounds.Looped(-chunks, chunks),
                AxisBounds.Unbounded.INSTANCE)));
    }
}
