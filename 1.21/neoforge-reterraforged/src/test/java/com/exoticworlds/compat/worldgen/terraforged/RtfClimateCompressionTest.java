package com.exoticworlds.compat.worldgen.terraforged;

import static com.exoticworlds.compat.worldgen.terraforged.RtfClimateRates.HALF;
import static com.exoticworlds.compat.worldgen.terraforged.RtfClimateRates.LAG_SAMPLES;
import static com.exoticworlds.compat.worldgen.terraforged.RtfClimateRates.SAMPLE_SEED;
import static com.exoticworlds.compat.worldgen.terraforged.RtfClimateRates.SPREAD;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.fold.WorldFolds;
import com.exoticworlds.shape.cuboid.model.CuboidShape;
import com.exoticworlds.shape.flat.model.FlatShape;
import com.exoticworlds.core.option.ShapeOptions;
import com.exoticworlds.shape.flat.model.ShapeFixtures;
import com.exoticworlds.shape.flat.model.WorldLoopBounds;
import com.exoticworlds.engine.noise.ClimateScaleCompression;
import com.exoticworlds.engine.noise.GenerationFoldContext;
import com.exoticworlds.shape.feature.compactbiomes.ClimateScale;
import com.exoticworlds.shape.feature.compactbiomes.CompactBiomes;
import com.exoticworlds.shape.flat.fold.PeriodicFold;
import com.exoticworlds.shape.flat.fold.PeriodicFolds;
import com.exoticworlds.shape.flat.fold.WrapDomain;

import net.minecraft.core.Direction;
import net.minecraft.world.level.dimension.LevelStem;
import raccoonman.reterraforged.data.worldgen.preset.settings.ClimateSettings;
import raccoonman.reterraforged.data.worldgen.preset.settings.Presets;
import raccoonman.reterraforged.world.worldgen.cell.Cell;
import raccoonman.reterraforged.world.worldgen.cell.climate.ClimateModule;
import raccoonman.reterraforged.world.worldgen.cell.continent.Continent;
import raccoonman.reterraforged.world.worldgen.cell.heightmap.Levels;
import raccoonman.reterraforged.world.worldgen.cell.rivermap.Rivermap;
import raccoonman.reterraforged.world.worldgen.util.Seed;

class RtfClimateCompressionTest {
    private static final int SEEDS = 8;

    private static final int MODULE_SEED = 7;

    private static final double RATE_TOLERANCE = 0.03;

    private static final double SHRINK_TOLERANCE = 0.1;

    private static final double EXACT = 1.0E-9;

    private static final int WORLD_HEIGHT = 384;

    private static final int SEA_LEVEL = 63;

    private static final float LAND_VALUE = 0.8F;

    private static final float CONTINENT_SLACK_BLOCKS = 450.0F;

    private static final int NARROW_CHUNKS = 64;

    private static final int SKEW_CHUNKS = 5;

    private static final int WIDE_CHUNKS = 5000;

    private static final int CUSTOM_FACTOR = 4;

    private static final double COMPRESSION = 4.0;

    private static final double FRACTIONAL_COMPRESSION = 2.5;

    private static final int CLIMATE_LINES = 4;

    private static final int CLIMATE_STEPS = 16384;

    private static final int CLIMATE_MAX_LAG = 1024;

    private static final float CLIMATE_STEP_BLOCKS = 4.0F;

    private static final int STRIP = 16;

    private static final float STEP_FACTOR = 4.0F;

    private static final float STEP_SLACK = 1.0E-5F;

    private static final int CROSS_LINES = 64;

    private static final RtfClimateScales DEFAULT_SCALES = scales(defaultModule(MODULE_SEED));

    private record Scales(float biomeFrequency, int temperatureScale, int moistureScale) implements RtfClimateScales {
        @Override
        public float exotic_worlds$getBiomeFrequency() {
            return this.biomeFrequency;
        }

        @Override
        public int exotic_worlds$getTemperatureScale() {
            return this.temperatureScale;
        }

        @Override
        public int exotic_worlds$getMoistureScale() {
            return this.moistureScale;
        }
    }

    private static final class AskedContinent implements Continent {
        private float lowestX = Float.POSITIVE_INFINITY;
        private float highestX = Float.NEGATIVE_INFINITY;

        @Override
        public float getEdgeValue(float x, float z) {
            this.lowestX = Math.min(this.lowestX, x);
            this.highestX = Math.max(this.highestX, x);
            return LAND_VALUE;
        }

        @Override
        public long getNearestCenter(float x, float z) {
            return 0L;
        }

        @Override
        public Rivermap getRivermap(int x, int z) {
            return null;
        }

        @Override
        public void apply(Cell cell, float x, float z) {
        }
    }

    @BeforeAll
    static void activate() {
        RtfLap.activate();
    }

    @Test
    void theRatesAreMeasuredOnReTerraForgedsOwnClimate() throws ReflectiveOperationException {
        List<RtfClimateRates.Sample> samples = new ArrayList<>();
        for (int seed = 0; seed < SEEDS; seed++) {
            ClimateModule module = defaultModule(MODULE_SEED + seed);
            samples.add(RtfClimateRates.Sample.of(seed, module, scales(module)));
        }

        double lattice = 0.0;
        double temperature = 0.0;
        double moistureX = 0.0;
        double moistureZ = 0.0;
        for (RtfClimateRates rates : samples.parallelStream().map(RtfClimateRates.Sample::measure).toList()) {
            lattice += rates.lattice();
            temperature += rates.temperature();
            moistureX += rates.moistureX();
            moistureZ += rates.moistureZ();
        }

        String measured = "lattice " + lattice / SEEDS + ", temperature z " + temperature / SEEDS + ", moisture x "
                + moistureX / SEEDS + ", moisture z " + moistureZ / SEEDS;
        assertRate(RtfClimateCompression.LATTICE_HALF_CELLS, lattice / SEEDS, measured);
        assertRate(RtfClimateCompression.TEMPERATURE_HALF_Z, temperature / SEEDS, measured);
        assertRate(RtfClimateCompression.MOISTURE_HALF_X, moistureX / SEEDS, measured);
        assertRate(RtfClimateCompression.MOISTURE_HALF_Z, moistureZ / SEEDS, measured);
    }

    @Test
    void theScalesAreReadFromTheModule() {
        ClimateSettings settings = Presets.makeRTFDefault().climate();
        RtfClimateScales scales = DEFAULT_SCALES;
        assertEquals(1.0F / settings.biomeShape.biomeSize, scales.exotic_worlds$getBiomeFrequency());
        assertTrue(scales.exotic_worlds$getTemperatureScale() > 0, "the temperature scale was kept");
        assertTrue(scales.exotic_worlds$getMoistureScale() > scales.exotic_worlds$getTemperatureScale(),
                "the moisture scale, 2.5 times the temperature's in the preset, was kept apart from it");
    }

    @Test
    void offAndCustomGiveTheirOwnFactor() {
        for (PeriodicFold fold : shapes(NARROW_CHUNKS, ClimateScale.OFF)) {
            assertEquals(ClimateScaleCompression.NO_COMPRESSION, factorInRouterBuild(fold, DEFAULT_SCALES));
        }

        for (PeriodicFold fold : shapes(NARROW_CHUNKS, ClimateScale.custom(CUSTOM_FACTOR))) {
            assertEquals(CUSTOM_FACTOR, factorInRouterBuild(fold, DEFAULT_SCALES));
        }
    }

    @Test
    void aCuboidKeepsTheModsOwnClimateSize() {
        for (ClimateScale scale : List.of(ClimateScale.AUTO, ClimateScale.custom(CUSTOM_FACTOR))) {
            WorldFold cuboid = WorldFolds.of(new CuboidShape(NARROW_CHUNKS, NARROW_CHUNKS, NARROW_CHUNKS),
                    ShapeOptions.DEFAULT.with(CompactBiomes.FEATURE.getOption(), scale));
            assertEquals(ClimateScaleCompression.NO_COMPRESSION, factorInRouterBuild(cuboid, DEFAULT_SCALES));
        }
    }

    @Test
    void autoFitsTheClimateIntoTheLapAndLeavesAWideWorldAlone() {
        PeriodicFold[] narrow = shapes(NARROW_CHUNKS, ClimateScale.AUTO);
        double torus = factorInRouterBuild(narrow[0], DEFAULT_SCALES);
        double alongX = factorInRouterBuild(narrow[1], DEFAULT_SCALES);
        double alongZ = factorInRouterBuild(narrow[2], DEFAULT_SCALES);
        assertTrue(alongX > ClimateScaleCompression.NO_COMPRESSION && alongZ > ClimateScaleCompression.NO_COMPRESSION,
                "a 1024-block lap is compressed: " + alongX + " along X, " + alongZ + " along Z");
        assertEquals(Math.max(alongX, alongZ), torus, EXACT);
        assertEquals(ClimateScaleCompression.CELLS_PER_LAP, lapBlocks(narrow[1], Direction.Axis.X) * alongX
                * RtfClimateCompression.LATTICE_HALF_CELLS
                / RtfClimateCompression.halfBlocks(Direction.Axis.X, DEFAULT_SCALES), EXACT);

        for (PeriodicFold fold : shapes(WIDE_CHUNKS, ClimateScale.AUTO)) {
            assertEquals(ClimateScaleCompression.NO_COMPRESSION, factorInRouterBuild(fold, DEFAULT_SCALES));
        }
    }

    @Test
    void theTemperatureDecidesAlongZAlone() {
        PeriodicFold[] narrow = shapes(NARROW_CHUNKS, ClimateScale.AUTO);
        RtfClimateScales wideTemperature = new Scales(DEFAULT_SCALES.exotic_worlds$getBiomeFrequency(),
                2 * DEFAULT_SCALES.exotic_worlds$getTemperatureScale(), DEFAULT_SCALES.exotic_worlds$getMoistureScale());
        assertEquals(factorInRouterBuild(narrow[1], DEFAULT_SCALES),
                factorInRouterBuild(narrow[1], wideTemperature), EXACT);
        assertTrue(factorInRouterBuild(narrow[2], wideTemperature)
                > factorInRouterBuild(narrow[2], DEFAULT_SCALES));
    }

    @Test
    void strongTakesTheFitOrFourWhicheverIsLarger() {
        PeriodicFold[] auto = shapes(NARROW_CHUNKS, ClimateScale.AUTO);
        PeriodicFold[] strong = shapes(NARROW_CHUNKS, ClimateScale.STRONG);
        for (int i = 0; i < auto.length; i++) {
            assertEquals(Math.max(ClimateScale.STRONG_FACTOR, factorInRouterBuild(auto[i], DEFAULT_SCALES)),
                    factorInRouterBuild(strong[i], DEFAULT_SCALES), EXACT);
        }
    }

    @Test
    void aFactorOfOneLeavesTheClimateAsItWas() {
        ClimateModule module = defaultModule(MODULE_SEED);
        PeriodicFold fold = shapes(NARROW_CHUNKS, ClimateScale.OFF)[0];
        RtfLap.Frame frame = RtfLap.getFrame();
        Random random = new Random(SAMPLE_SEED);
        try (RtfLap.Frame.Scope lap = frame.bind(fold)) {
            for (int i = 0; i < LAG_SAMPLES; i++) {
                float rawX = (float) (random.nextDouble() * SPREAD);
                float rawZ = (float) (random.nextDouble() * SPREAD);
                float x = frame.shiftX(rawX, rawZ);
                float z = frame.shiftZ(rawZ);
                Cell plain = climate(module, x, z);
                Cell compressed;
                try (RtfLap.Frame.Scope once = frame.compress(ClimateScaleCompression.NO_COMPRESSION)) {
                    compressed = climate(module, x, z);
                }

                assertEquals(plain.regionTemperature, compressed.regionTemperature);
                assertEquals(plain.regionMoisture, compressed.regionMoisture);
                assertEquals(plain.biomeRegionId, compressed.biomeRegionId);
                assertEquals(plain.macroBiomeId, compressed.macroBiomeId);
            }
        }
    }

    @Test
    void compressionShrinksTheClimateAndAsksTheContinentAboutTheWorld() {
        AskedContinent continent = new AskedContinent();
        ClimateModule module = new ClimateModule(new Seed(MODULE_SEED), continent, null,
                Presets.makeRTFDefault().climate(), new Levels(WORLD_HEIGHT, SEA_LEVEL));
        PeriodicFold fold = shapes(WIDE_CHUNKS, ClimateScale.OFF)[0];
        RtfLap.Frame frame = RtfLap.getFrame();
        double plain;
        double compressed;
        try (RtfLap.Frame.Scope lap = frame.bind(fold)) {
            plain = temperatureHalfAlongZ(module, frame, ClimateScaleCompression.NO_COMPRESSION);
            compressed = temperatureHalfAlongZ(module, frame, COMPRESSION);
        }

        assertEquals(COMPRESSION, plain / compressed, COMPRESSION * SHRINK_TOLERANCE,
                "temperature half correlation " + plain + " blocks plain, " + compressed + " compressed");
        assertTrue(continent.lowestX >= -CONTINENT_SLACK_BLOCKS
                        && continent.highestX <= SPREAD + CONTINENT_SLACK_BLOCKS,
                "the continent was asked between " + continent.lowestX + " and " + continent.highestX
                        + ", the climate was read between 0 and " + SPREAD);
    }

    // Positions enter the climate moved onto [0, lap), so its lattice closes where a canonical coordinate passes zero.
    @Test
    void theCompressedBiomeCellsJoinWhereTheLatticeCloses() {
        ClimateModule module = defaultModule(MODULE_SEED);
        for (PeriodicFold fold : shapes(NARROW_CHUNKS, ClimateScale.OFF)) {
            RtfLap.Frame frame = RtfLap.getFrame();
            try (RtfLap.Frame.Scope lap = frame.bind(fold)) {
                for (Direction.Axis axis : new Direction.Axis[] {Direction.Axis.X, Direction.Axis.Z}) {
                    if (fold.getBlockLattice().getAxis(axis).isLooped()) {
                        for (double factor : new double[] {COMPRESSION, FRACTIONAL_COMPRESSION}) {
                            assertJoinedAt(module, frame, fold, axis, 0, factor);
                            assertJoinedAt(module, frame, fold, axis, fold.getBlockLattice().getAxis(axis).lowerBound
                                    + fold.getBlockLattice().getAxis(axis).domainLength, factor);
                        }
                    }
                }
            }
        }
    }

    @Test
    void theCompressedBiomeCellsJoinOnASkewedLattice() {
        ClimateModule module = defaultModule(MODULE_SEED);
        PeriodicFold fold = skewed(NARROW_CHUNKS, ClimateScale.OFF);
        RtfLap.Frame frame = RtfLap.getFrame();
        try (RtfLap.Frame.Scope lap = frame.bind(fold)) {
            for (Direction.Axis axis : new Direction.Axis[] {Direction.Axis.X, Direction.Axis.Z}) {
                for (double factor : new double[] {ClimateScaleCompression.NO_COMPRESSION, COMPRESSION,
                        FRACTIONAL_COMPRESSION}) {
                    assertJoinedAt(module, frame, fold, axis, 0, factor);
                    assertJoinedAt(module, frame, fold, axis, domain(fold, axis).lowerBound
                            + domain(fold, axis).domainLength, factor);
                }
            }
        }
    }

    @Test
    void aSkewedLatticeFitsItsClimateAsTheTorusOfItsLaps() {
        PeriodicFold torus = PeriodicFolds.of(ShapeFixtures.torus(WorldLoopBounds.ofWidth(NARROW_CHUNKS)),
                ShapeOptions.DEFAULT.with(CompactBiomes.FEATURE.getOption(), ClimateScale.AUTO));
        assertEquals(factorInRouterBuild(torus, DEFAULT_SCALES),
                factorInRouterBuild(skewed(NARROW_CHUNKS, ClimateScale.AUTO), DEFAULT_SCALES), EXACT);
    }

    @Test
    void theFrameIsLeftAsItWasFound() {
        RtfLap.Frame frame = RtfLap.getFrame();
        PeriodicFold fold = shapes(NARROW_CHUNKS, ClimateScale.OFF)[0];
        try (RtfLap.Frame.Scope lap = frame.bind(fold)) {
            try (RtfLap.Frame.Scope compressed = frame.compress(COMPRESSION);
                    RtfLap.Frame.Scope expanded = frame.expand()) {
                assertEquals(lapBlocks(fold, Direction.Axis.X), frame.lap(Direction.Axis.X), EXACT);
                assertEquals(ClimateScaleCompression.NO_COMPRESSION, frame.getCompression());
            }

            assertEquals(lapBlocks(fold, Direction.Axis.X), frame.lap(Direction.Axis.X), EXACT);
            assertEquals(ClimateScaleCompression.NO_COMPRESSION, frame.getCompression());
        }
    }

    @Test
    void theJoinBreaksWhereAFractionalFactorLeavesTheLapUncompressed() {
        ClimateModule module = defaultModule(MODULE_SEED);
        PeriodicFold fold = shapes(NARROW_CHUNKS, ClimateScale.OFF)[0];
        int span = fold.getBlockLattice().getZ().domainLength;
        int crossMin = fold.getBlockLattice().getZ().lowerBound;
        RtfLap.Frame frame = RtfLap.getFrame();
        float[] edge = new float[2 * STRIP + 1];
        int jumps = 0;
        try (RtfLap.Frame.Scope lap = frame.bind(fold)) {
            for (int line = 0; line < CROSS_LINES; line++) {
                float cross = frame.shiftZ(crossMin + line * span / (float) CROSS_LINES);
                for (int i = 0; i <= 2 * STRIP; i++) {
                    float along = frame.shiftX(i - STRIP, cross);
                    edge[i] = climate(module, (float) (along * FRACTIONAL_COMPRESSION),
                            (float) (cross * FRACTIONAL_COMPRESSION)).biomeRegionEdge;
                }

                if (!isStepJoined(edge)) {
                    jumps++;
                }
            }
        }

        assertTrue(jumps > CROSS_LINES / 2, "the uncompressed lap jumped on " + jumps + " of " + CROSS_LINES
                + " lines");
    }

    private static void assertJoinedAt(ClimateModule module, RtfLap.Frame frame, PeriodicFold fold,
            Direction.Axis axis, int join, double factor) {
        Direction.Axis crossAxis = axis == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X;
        int span = domain(fold, axis).domainLength;
        boolean isCrossLooped = domain(fold, crossAxis).isLooped();
        int crossMin = isCrossLooped ? domain(fold, crossAxis).lowerBound : -span / 2;
        int crossSpan = isCrossLooped ? domain(fold, crossAxis).domainLength : span;
        float[] edge = new float[2 * STRIP + 1];
        for (int line = 0; line < CROSS_LINES; line++) {
            int cross = crossMin + line * crossSpan / CROSS_LINES;
            for (int i = 0; i <= 2 * STRIP; i++) {
                float along = join - STRIP + i;
                Cell cell = axis == Direction.Axis.X
                        ? compressedClimate(module, frame, along, cross, factor)
                        : compressedClimate(module, frame, cross, along, factor);
                edge[i] = cell.biomeRegionEdge;
            }

            assertTrue(isStepJoined(edge), "the biome cell edge jumps across " + join + " on " + axis + " at "
                    + cross + " with factor " + factor);
        }
    }

    private static boolean isStepJoined(float[] values) {
        float seamStep = Math.abs(values[STRIP] - values[STRIP - 1]);
        float besideStep = 0.0F;
        for (int i = 0; i < 2 * STRIP; i++) {
            if (i != STRIP - 1) {
                besideStep = Math.max(besideStep, Math.abs(values[i + 1] - values[i]));
            }
        }

        return seamStep <= STEP_FACTOR * besideStep + STEP_SLACK;
    }

    private static double temperatureHalfAlongZ(ClimateModule module, RtfLap.Frame frame, double factor) {
        int lines = CLIMATE_LINES;
        double sum = 0.0;
        float[][] values = new float[lines][CLIMATE_STEPS + CLIMATE_MAX_LAG];
        for (int line = 0; line < lines; line++) {
            float x = line * (float) SPREAD / lines;
            for (int step = 0; step < values[line].length; step++) {
                values[line][step] = compressedClimate(module, frame, x, step * CLIMATE_STEP_BLOCKS, factor)
                        .regionTemperature;
            }
        }

        for (float[] line : values) {
            for (int i = 0; i < CLIMATE_STEPS; i++) {
                sum += line[i];
            }
        }

        double mean = sum / (lines * CLIMATE_STEPS);
        double[] products = new double[CLIMATE_MAX_LAG + 1];
        for (float[] line : values) {
            for (int i = 0; i < CLIMATE_STEPS; i++) {
                for (int lag = 0; lag <= CLIMATE_MAX_LAG; lag++) {
                    products[lag] += (line[i] - mean) * (line[i + lag] - mean);
                }
            }
        }

        double before = 1.0;
        for (int lag = 1; lag <= CLIMATE_MAX_LAG; lag++) {
            double correlation = products[lag] / products[0];
            if (correlation <= HALF) {
                return (lag - 1 + (before - HALF) / (before - correlation)) * CLIMATE_STEP_BLOCKS;
            }

            before = correlation;
        }

        throw new AssertionError("the temperature never fell to half its correlation at factor " + factor);
    }

    private static Cell compressedClimate(ClimateModule module, RtfLap.Frame frame, float x, float z,
            double factor) {
        float shiftedX = frame.shiftX(x, z);
        float shiftedZ = frame.shiftZ(z);
        if (factor == ClimateScaleCompression.NO_COMPRESSION) {
            return climate(module, shiftedX, shiftedZ);
        }

        try (RtfLap.Frame.Scope compressed = frame.compress(factor)) {
            return climate(module, (float) (shiftedX * factor), (float) (shiftedZ * factor));
        }
    }

    private static Cell climate(ClimateModule module, float x, float z) {
        Cell cell = new Cell();
        module.apply(cell, x, z, x, z, true);
        return cell;
    }

    private static PeriodicFold[] shapes(int chunks, ClimateScale scale) {
        ShapeOptions options = ShapeOptions.DEFAULT.with(CompactBiomes.FEATURE.getOption(), scale);
        return new PeriodicFold[] {
                PeriodicFolds.of(ShapeFixtures.torus(WorldLoopBounds.ofWidth(chunks)), options),
                PeriodicFolds.of(ShapeFixtures.cylinder(WorldLoopBounds.ofWidth(Direction.Axis.X, chunks)), options),
                PeriodicFolds.of(ShapeFixtures.cylinder(WorldLoopBounds.ofWidth(Direction.Axis.Z, chunks)), options)};
    }

    private static PeriodicFold skewed(int chunks, ClimateScale scale) {
        return PeriodicFolds.of(new FlatShape(WorldLoopBounds.ofWidth(chunks), SKEW_CHUNKS, null),
                ShapeOptions.DEFAULT.with(CompactBiomes.FEATURE.getOption(), scale));
    }

    private static WrapDomain domain(PeriodicFold fold, Direction.Axis axis) {
        return axis == Direction.Axis.X ? fold.getBlockLattice().getX() : fold.getBlockLattice().getZ();
    }

    private static double lapBlocks(PeriodicFold fold, Direction.Axis axis) {
        return fold.getBlockLattice().getAxis(axis).domainLength;
    }

    private static ClimateModule defaultModule(int seed) {
        return new ClimateModule(new Seed(seed), new AskedContinent(), null, Presets.makeRTFDefault().climate(),
                new Levels(WORLD_HEIGHT, SEA_LEVEL));
    }

    private static RtfClimateScales scales(ClimateModule module) {
        return (RtfClimateScales) (Object) module;
    }

    private static void assertRate(double pinned, double measured, String readings) {
        assertEquals(pinned, measured, pinned * RATE_TOLERANCE, readings);
    }

    private static double factorInRouterBuild(WorldFold fold, RtfClimateScales scales) {
        return GenerationFoldContext.withRouterBuild(fold, LevelStem.OVERWORLD, List.of(CompactBiomes.FEATURE),
                () -> RtfClimateCompression.factor(fold, scales));
    }

}
