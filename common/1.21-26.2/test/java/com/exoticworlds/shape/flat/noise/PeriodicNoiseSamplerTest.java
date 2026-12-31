package com.exoticworlds.shape.flat.noise;

import com.exoticworlds.shape.flat.model.FlatShape;
import com.exoticworlds.shape.flat.model.ShapeFixtures;
import com.exoticworlds.core.option.ShapeOptions;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.shape.flat.model.WorldLoopBounds;
import com.exoticworlds.engine.noise.DensityFunctionSlotAxes;
import com.exoticworlds.engine.noise.GenerationFoldContext;
import com.exoticworlds.engine.noise.SlotAxes;
import com.exoticworlds.shape.flat.fold.DeckGroupFold;
import com.exoticworlds.shape.flat.fold.PeriodicFold;
import com.exoticworlds.shape.flat.fold.PeriodicFolds;
import com.exoticworlds.shape.flat.fold.TranslationLattice;
import com.exoticworlds.shape.flat.fold.WrapDomain;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Random;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;


import static com.exoticworlds.shape.flat.fold.WorldFoldFixture.ODD_BOUNDS;
import static com.exoticworlds.shape.flat.fold.WorldFoldFixture.SQUARE;
import static com.exoticworlds.shape.flat.fold.WorldFoldFixture.UNEVEN_BOUNDS;
import static com.exoticworlds.shape.flat.fold.WorldFoldFixture.X_ONLY_BOUNDS;

import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.synth.ImprovedNoise;

class PeriodicNoiseSamplerTest {
    private static final long SEED = 0x0153EL;
    private static final int LINE_SAMPLES = 256;
    private static final double MIN_SPREAD = 0.1;
    private static final int SIXTEENTHS = 16;

    private static final long[] WORLD_SEEDS = {0x0153EL, 0xC0FFEEL, -1234567890123456789L};

    private static final double[] SCALES = {0.25, 1.0, 100.0, 1.17};

    private static final double[] PARITY_SCALES = {0.25, 1.0, 100.0};

    private static final double[][] Y_PARAMS = {{0.0, 0.0}, {1.0, 2.0}};

    private static final PeriodicFold EVEN = torus(SQUARE);
    private static final PeriodicFold ODD = torus(ODD_BOUNDS);
    private static final PeriodicFold UNEVEN = torus(UNEVEN_BOUNDS);
    private static final PeriodicFold X_ONLY = PeriodicFolds.of(ShapeFixtures.cylinder(X_ONLY_BOUNDS));

    private static final List<PeriodicFold> BOTH_AXES = List.of(EVEN, ODD, UNEVEN);
    private static final List<PeriodicFold> WRAPPED_X = List.of(EVEN, ODD, UNEVEN, X_ONLY);

    private static PeriodicFold torus(WorldLoopBounds bounds) {
        return PeriodicFolds.of(ShapeFixtures.torus(bounds));
    }

    @SuppressWarnings("ArrayRecordComponent")
    private record NoiseInstance(ImprovedNoise vanilla, byte[] permutations, double xo, double yo, double zo) {
        static NoiseInstance of(long worldSeed) {
            ImprovedNoise vanilla = new ImprovedNoise(new LegacyRandomSource(worldSeed));
            RandomSource random = new LegacyRandomSource(worldSeed);
            double xo = random.nextDouble() * 256.0;
            double yo = random.nextDouble() * 256.0;
            double zo = random.nextDouble() * 256.0;
            byte[] permutations = new byte[256];
            for (int i = 0; i < 256; i++) {
                permutations[i] = (byte) i;
            }

            for (int i = 0; i < 256; i++) {
                int offset = random.nextInt(256 - i);
                byte tmp = permutations[i];
                permutations[i] = permutations[i + offset];
                permutations[i + offset] = tmp;
            }

            assertEquals(vanilla.xo, xo);
            assertEquals(vanilla.yo, yo);
            assertEquals(vanilla.zo, zo);
            return new NoiseInstance(vanilla, permutations, xo, yo, zo);
        }

        double sample(PeriodicFold fold, double scale,
                double x, double y, double z, double yScale, double yFudge) {
            return sample(fold, SlotAxes.DEFAULT, scale, x, y, z, yScale, yFudge);
        }

        double sample(PeriodicFold fold, SlotAxes axes, double scale,
                double x, double y, double z, double yScale, double yFudge) {
            GenerationFoldContext.Context context = GenerationFoldContext.getContext();

            try (GenerationFoldContext.Context.BindingScope bindingScope = context.bind(fold, axes, scale,
                    GenerationFoldContext.UNDECLARED_VERTICAL_SHARE)) {
                return PeriodicNoiseSampler.sample(PeriodicNoiseSampler.lattice(permutations, xo, yo, zo, fold,
                        context, LapFloor.of(fold)), x, y, z, yScale, yFudge);
            }
        }
    }

    private static double blockInDomain(Random random, WrapDomain domain) {
        return domain.lowerBound + random.nextInt(domain.domainLength) + sixteenth(random);
    }

    private static double lineCoord(Random random, WrapDomain domain, int step) {
        if (domain instanceof WrapDomain.Noop) {
            return -2048.0 + step * (4096.0 / LINE_SAMPLES) + sixteenth(random);
        }

        return domain.lowerBound + step * ((double) domain.domainLength / LINE_SAMPLES) + sixteenth(random);
    }

    private static double sixteenth(Random random) {
        return random.nextInt(SIXTEENTHS) / (double) SIXTEENTHS;
    }

    private static double sampleY(Random random) {
        return random.nextInt(384) - 64 + random.nextDouble();
    }

    private static String at(WorldFold fold, long worldSeed, double scale) {
        return "in " + fold + " with seed " + worldSeed + " and scale " + scale;
    }

    @Nested
    class PeriodDerivation {
        @Test
        void roundsClampsAndPassesUnboundedThrough() {
            WrapDomain evenX = EVEN.getBlockLattice().getX();
            LapFloor torus = LapFloor.of(EVEN);
            assertEquals(LapFloor.TWO_CELLS, torus);
            assertEquals(256, PeriodicNoiseSampler.period(evenX, 0.25, torus));
            assertEquals(1024, PeriodicNoiseSampler.period(evenX, 1.0, torus));
            assertEquals(102400, PeriodicNoiseSampler.period(evenX, 100.0, torus));
            assertEquals(94, PeriodicNoiseSampler.period(ODD.getBlockLattice().getX(), 1.17, LapFloor.of(ODD)));
            assertEquals(2, PeriodicNoiseSampler.period(evenX, 2.0 / 1024.0, torus));
            assertEquals(2, PeriodicNoiseSampler.period(evenX, 1.0 / 2048.0, torus));
            assertEquals(0, PeriodicNoiseSampler.period(X_ONLY.getBlockLattice().getZ(), 1.0, LapFloor.of(X_ONLY)));
        }

        @Test
        void holdsAStarvedOctaveOnACylinderAndFloorsItOnATorus() {
            LapFloor cylinder = LapFloor.of(X_ONLY);
            WrapDomain ring = X_ONLY.getBlockLattice().getX();
            assertEquals(LapFloor.HELD, cylinder);
            assertEquals(PeriodicNoiseSampler.HELD_PERIOD, PeriodicNoiseSampler.period(ring, 1.0 / 2048.0, cylinder));
            assertEquals(2, PeriodicNoiseSampler.period(ring, 2.0 / 1024.0, cylinder));
            assertEquals(2, PeriodicNoiseSampler.period(EVEN.getBlockLattice().getX(), 1.0 / 2048.0,
                    LapFloor.of(EVEN)));
        }
    }

    @Nested
    class XAxis {
        @Test
        void agreesOneWorldWidthApartAlongTheWholeSeamLine() {
            Random random = new Random(SEED);
            for (PeriodicFold fold : WRAPPED_X) {
                double periodBlocks = fold.getBlockLattice().getX().domainLength;
                for (long worldSeed : WORLD_SEEDS) {
                    NoiseInstance noise = NoiseInstance.of(worldSeed);
                    for (double scale : SCALES) {
                        for (double[] yParams : Y_PARAMS) {
                            for (int i = 0; i < LINE_SAMPLES; i++) {
                                double x = blockInDomain(random, fold.getBlockLattice().getX());
                                double y = sampleY(random);
                                double z = lineCoord(random, fold.getBlockLattice().getZ(), i);

                                double base = noise.sample(fold, scale, x, y, z, yParams[0], yParams[1]);
                                double lap = noise.sample(fold, scale, x + periodBlocks, y, z, yParams[0], yParams[1]);
                                assertEquals(base, lap,
                                        () -> "sample(" + x + ", " + y + ", " + z + ") vs one X lap "
                                                + at(fold, worldSeed, scale));
                            }
                        }
                    }
                }
            }
        }
    }

    @Nested
    class ZAxis {
        @Test
        void agreesOneWorldWidthApartAlongTheWholeSeamLine() {
            Random random = new Random(SEED);
            for (PeriodicFold fold : BOTH_AXES) {
                double periodBlocks = fold.getBlockLattice().getZ().domainLength;
                for (long worldSeed : WORLD_SEEDS) {
                    NoiseInstance noise = NoiseInstance.of(worldSeed);
                    for (double scale : SCALES) {
                        for (double[] yParams : Y_PARAMS) {
                            for (int i = 0; i < LINE_SAMPLES; i++) {
                                double x = lineCoord(random, fold.getBlockLattice().getX(), i);
                                double y = sampleY(random);
                                double z = blockInDomain(random, fold.getBlockLattice().getZ());

                                double base = noise.sample(fold, scale, x, y, z, yParams[0], yParams[1]);
                                double lap = noise.sample(fold, scale, x, y, z + periodBlocks, yParams[0], yParams[1]);
                                assertEquals(base, lap,
                                        () -> "sample(" + x + ", " + y + ", " + z + ") vs one Z lap "
                                                + at(fold, worldSeed, scale));
                            }
                        }
                    }
                }
            }
        }
    }

    @Nested
    class Corner {
        @Test
        void agreesWhenBothAxesWrapAtOnce() {
            Random random = new Random(SEED);
            for (PeriodicFold fold : BOTH_AXES) {
                double xPeriodBlocks = fold.getBlockLattice().getX().domainLength;
                double zPeriodBlocks = fold.getBlockLattice().getZ().domainLength;
                for (long worldSeed : WORLD_SEEDS) {
                    NoiseInstance noise = NoiseInstance.of(worldSeed);
                    for (double scale : SCALES) {
                        for (double[] yParams : Y_PARAMS) {
                            for (int i = 0; i < LINE_SAMPLES; i++) {
                                double x = blockInDomain(random, fold.getBlockLattice().getX());
                                double y = sampleY(random);
                                double z = blockInDomain(random, fold.getBlockLattice().getZ());

                                double base = noise.sample(fold, scale, x, y, z, yParams[0], yParams[1]);
                                double corner = noise.sample(fold, scale,
                                        x + xPeriodBlocks, y, z + zPeriodBlocks, yParams[0], yParams[1]);
                                assertEquals(base, corner,
                                        () -> "sample(" + x + ", " + y + ", " + z + ") vs the corner lap "
                                                + at(fold, worldSeed, scale));
                            }
                        }
                    }
                }
            }
        }
    }

    @Nested
    class VanillaParity {
        @Test
        @SuppressWarnings("deprecation")
        void reproducesVanillaBitForBitWhenThePeriodIsAMultipleOf256() {
            Random random = new Random(SEED);
            for (PeriodicFold fold : List.of(EVEN, X_ONLY)) {
                for (long worldSeed : WORLD_SEEDS) {
                    NoiseInstance noise = NoiseInstance.of(worldSeed);
                    for (double scale : PARITY_SCALES) {
                        for (double[] yParams : Y_PARAMS) {
                            for (int i = 0; i < LINE_SAMPLES; i++) {
                                double x = blockInDomain(random, fold.getBlockLattice().getX());
                                double y = sampleY(random);
                                double z = lineCoord(random, fold.getBlockLattice().getZ(), i);

                                double periodic = noise.sample(fold, scale, x, y, z, yParams[0], yParams[1]);
                                double vanilla = noise.vanilla().noise(x * scale, y, z * scale, yParams[0], yParams[1]);
                                assertEquals(vanilla, periodic,
                                        () -> "sample(" + x + ", " + y + ", " + z + ") vs vanilla "
                                                + at(fold, worldSeed, scale));
                            }
                        }
                    }
                }
            }
        }
    }

    @Nested
    class LowestPeriod {
        private static final double TINY_SCALE = 1.0 / 2048.0;

        @Test
        void closesTheLapAtPeriodOne() {
            Random random = new Random(SEED);
            double periodBlocks = EVEN.getBlockLattice().getX().domainLength;
            for (long worldSeed : WORLD_SEEDS) {
                NoiseInstance noise = NoiseInstance.of(worldSeed);
                for (int i = 0; i < LINE_SAMPLES; i++) {
                    double x = blockInDomain(random, EVEN.getBlockLattice().getX());
                    double y = sampleY(random);
                    double z = blockInDomain(random, EVEN.getBlockLattice().getZ());

                    double base = noise.sample(EVEN, TINY_SCALE, x, y, z, 0.0, 0.0);
                    double lap = noise.sample(EVEN, TINY_SCALE, x + periodBlocks, y, z, 0.0, 0.0);
                    assertTrue(Double.isFinite(base),
                            () -> "sample(" + x + ", " + y + ", " + z + ") is not finite at period 1");
                    assertEquals(base, lap,
                            () -> "sample(" + x + ", " + y + ", " + z + ") vs one X lap at period 1");
                }
            }
        }
    }

    @Nested
    class HeldOctave {
        private static final double STARVED_SCALE = 1.0 / 2048.0;

        @Test
        void aCylinderHoldsAStarvedOctaveAroundTheRingAndVariesAlongTheOpenAxis() {
            Random random = new Random(SEED);
            WrapDomain ring = X_ONLY.getBlockLattice().getX();
            WrapDomain open = X_ONLY.getBlockLattice().getZ();
            for (long worldSeed : WORLD_SEEDS) {
                NoiseInstance noise = NoiseInstance.of(worldSeed);
                double min = Double.MAX_VALUE;
                double max = -Double.MAX_VALUE;
                for (int i = 0; i < LINE_SAMPLES; i++) {
                    double y = sampleY(random);
                    double z = lineCoord(random, open, i);
                    double x = blockInDomain(random, ring);
                    double elsewhere = blockInDomain(random, ring);

                    double base = noise.sample(X_ONLY, STARVED_SCALE, x, y, z, 0.0, 0.0);
                    double around = noise.sample(X_ONLY, STARVED_SCALE, elsewhere, y, z, 0.0, 0.0);
                    assertEquals(base, around,
                            () -> "a starved octave varies around the ring between x=" + x + " and x=" + elsewhere
                                    + " at z=" + z + " with seed " + worldSeed);
                    min = Math.min(min, base);
                    max = Math.max(max, base);
                }

                double spread = max - min;
                assertTrue(spread >= MIN_SPREAD,
                        () -> "a held octave is flat along the open axis, spread " + spread + " with seed " + worldSeed);
            }
        }
    }

    @Nested
    class SkewedLattice {
        private static final List<DeckGroupFold> SKEWED = List.of(
                new DeckGroupFold(FlatShape.latticeTorus(SQUARE, 5), ShapeOptions.DEFAULT),
                new DeckGroupFold(FlatShape.latticeTorus(ODD_BOUNDS, 2), ShapeOptions.DEFAULT),
                new DeckGroupFold(FlatShape.latticeTorus(UNEVEN_BOUNDS, -11), ShapeOptions.DEFAULT));

        private static final double[] SKEWED_SCALES = {0.25, 1.0, 100.0, 1.17, 1.0 / 2048.0};

        private static final double[] SEAM_SCALES = {0.25, 1.0, 1.17, 1.0 / 2048.0};

        private static final double SEAM_STEP = 1.0 / 1024.0;

        private static final double GRADIENT_BOUND = 8.0;

        private static final double FLOAT_SLACK = 1.0E-5;

        private static final double X_DIVISOR = 64.0;

        private static final double Z_DIVISOR = 16.0;

        @Test
        void agreesAtEveryCopyUnderBothDeckGenerators() {
            Random random = new Random(SEED);
            for (DeckGroupFold fold : SKEWED) {
                TranslationLattice lattice = fold.getBlockLattice();
                double widthBlocks = lattice.getX().domainLength;
                double heightBlocks = lattice.getZ().domainLength;
                double skewBlocks = lattice.getSkew();
                double[][] copies = {{widthBlocks, 0.0}, {skewBlocks, heightBlocks}, {skewBlocks - widthBlocks, heightBlocks}, {-2.0 * skewBlocks, -2.0 * heightBlocks}};
                for (long worldSeed : WORLD_SEEDS) {
                    NoiseInstance noise = NoiseInstance.of(worldSeed);
                    for (double scale : SKEWED_SCALES) {
                        for (double[] yParams : Y_PARAMS) {
                            for (int i = 0; i < LINE_SAMPLES; i++) {
                                double x = blockInDomain(random, lattice.getX());
                                double y = sampleY(random);
                                double z = blockInDomain(random, lattice.getZ());
                                double base = noise.sample(fold, scale, x, y, z, yParams[0], yParams[1]);
                                for (double[] copy : copies) {
                                    double moved = noise.sample(fold, scale, x + copy[0], y, z + copy[1],
                                            yParams[0], yParams[1]);
                                    assertEquals(base, moved, () -> "sample(" + x + ", " + y + ", " + z
                                            + ") vs its copy " + copy[0] + ", " + copy[1]
                                            + " " + at(fold, worldSeed, scale));
                                }
                            }
                        }
                    }
                }
            }
        }

        @Test
        void slotFramesAgreeAtEveryCopy() {
            Random random = new Random(SEED);
            for (DeckGroupFold fold : SKEWED) {
                TranslationLattice lattice = fold.getBlockLattice();
                double skewBlocks = lattice.getSkew();
                double heightBlocks = lattice.getZ().domainLength;
                double widthBlocks = lattice.getX().domainLength;
                for (long worldSeed : WORLD_SEEDS) {
                    NoiseInstance noise = NoiseInstance.of(worldSeed);
                    for (double scale : SKEWED_SCALES) {
                        for (int i = 0; i < LINE_SAMPLES; i++) {
                            double x = blockInDomain(random, lattice.getX());
                            double z = blockInDomain(random, lattice.getZ());
                            double y = sampleY(random);
                            assertEquals(shiftB(noise, fold, scale, x, z),
                                    shiftB(noise, fold, scale, x + skewBlocks, z + heightBlocks),
                                    () -> "shift_b frame at " + x + ", " + z + " " + at(fold, worldSeed, scale));
                            assertEquals(divided(noise, fold, scale, x, y, z),
                                    divided(noise, fold, scale, x + skewBlocks - widthBlocks, y, z + heightBlocks),
                                    () -> "divided frame at " + x + ", " + z + " " + at(fold, worldSeed, scale));
                        }
                    }
                }
            }
        }

        @Test
        void neverJumpsAcrossTheFoldBoundary() {
            Random random = new Random(SEED);
            for (DeckGroupFold fold : SKEWED) {
                TranslationLattice lattice = fold.getBlockLattice();
                for (long worldSeed : WORLD_SEEDS) {
                    NoiseInstance noise = NoiseInstance.of(worldSeed);
                    for (double scale : SEAM_SCALES) {
                        double flooredScale = (double) LapFloor.TWO_CELLS.period
                                / Math.min(lattice.getX().domainLength, lattice.getZ().domainLength);
                        double bound = GRADIENT_BOUND * Math.max(scale, flooredScale) * 2.0 * SEAM_STEP + FLOAT_SLACK;
                        for (int i = 0; i < LINE_SAMPLES; i++) {
                            double y = sampleY(random);
                            double x = lineCoord(random, lattice.getX(), i);
                            double seamZ = lattice.getZ().upperBound;
                            double acrossZ = Math.abs(noise.sample(fold, scale, x, y, seamZ - SEAM_STEP, 0.0, 0.0)
                                    - noise.sample(fold, scale, x, y, seamZ + SEAM_STEP, 0.0, 0.0));
                            assertTrue(acrossZ <= bound, () -> "jump " + acrossZ + " across the Z seam at x=" + x
                                    + " " + at(fold, worldSeed, scale));

                            double z = lineCoord(random, lattice.getZ(), i);
                            double seamX = lattice.getX().upperBound;
                            double acrossX = Math.abs(noise.sample(fold, scale, seamX - SEAM_STEP, y, z, 0.0, 0.0)
                                    - noise.sample(fold, scale, seamX + SEAM_STEP, y, z, 0.0, 0.0));
                            assertTrue(acrossX <= bound, () -> "jump " + acrossX + " across the X seam at z=" + z
                                    + " " + at(fold, worldSeed, scale));
                        }
                    }
                }
            }
        }

        @Test
        void outputVariesAroundTheWorld() {
            Random random = new Random(SEED);
            for (DeckGroupFold fold : SKEWED) {
                TranslationLattice lattice = fold.getBlockLattice();
                for (long worldSeed : WORLD_SEEDS) {
                    NoiseInstance noise = NoiseInstance.of(worldSeed);
                    for (double scale : SCALES) {
                        double min = Double.MAX_VALUE;
                        double max = -Double.MAX_VALUE;
                        double y = sampleY(random);
                        for (int i = 0; i < LINE_SAMPLES; i++) {
                            double value = noise.sample(fold, scale, lineCoord(random, lattice.getX(), i), y,
                                    lineCoord(random, lattice.getZ(), i), 0.0, 0.0);
                            min = Math.min(min, value);
                            max = Math.max(max, value);
                        }

                        double spread = max - min;
                        assertTrue(spread >= MIN_SPREAD, () -> "spread around the world is " + spread + " "
                                + at(fold, worldSeed, scale));
                    }
                }
            }
        }

        @Test
        void aSkewRoundingToNoWholeCellStillTiltsTheField() {
            PeriodicFold torus = torus(SQUARE);
            PeriodicFold skewed = new DeckGroupFold(FlatShape.latticeTorus(SQUARE, 5), ShapeOptions.DEFAULT);
            double starved = 1.0 / 2048.0;
            NoiseInstance noise = NoiseInstance.of(SEED);
            double z = skewed.getBlockLattice().getZ().upperBound - 1.0;
            assertTrue(noise.sample(torus, starved, 0.0, 0.0, z, 0.0, 0.0)
                    != noise.sample(skewed, starved, 0.0, 0.0, z, 0.0, 0.0));
        }

        private static double shiftB(NoiseInstance noise, PeriodicFold fold, double scale, double x, double z) {
            return noise.sample(fold, DensityFunctionSlotAxes.SHIFT_B, scale, z, x, 0.0, 0.0, 0.0);
        }

        private static double divided(NoiseInstance noise, PeriodicFold fold, double scale, double x, double y,
                double z) {
            GenerationFoldContext.Context getContext = GenerationFoldContext.getContext();
            try (GenerationFoldContext.Context.BindingScope bindingScope = getContext.bind(fold,
                    SlotAxes.DEFAULT, scale, GenerationFoldContext.UNDECLARED_VERTICAL_SHARE);
                    GenerationFoldContext.Context.DivisorScope divisorScope = getContext.withDivisors(
                            new AxisDivisors(X_DIVISOR, Z_DIVISOR))) {
                return PeriodicNoiseSampler.sample(PeriodicNoiseSampler.lattice(noise.permutations(), noise.xo(),
                        noise.yo(), noise.zo(), fold, getContext, LapFloor.of(fold)), x, y, z, 0.0, 0.0);
            }
        }
    }

    @Nested
    class ClosedLattice {
        private static final long X_PERIOD = 3L;

        private static final long Z_PERIOD = 5L;

        private static final double OPEN_SCALE = 1.0 / 512.0;

        private static final double NO_Y_SCALE = 0.0;

        private static final double NO_FUDGE = 0.0;

        private static final List<PeriodicFold> CLOSED_FOLDS = List.of(EVEN, UNEVEN,
                new DeckGroupFold(FlatShape.latticeTorus(SQUARE, 5), ShapeOptions.DEFAULT),
                new DeckGroupFold(FlatShape.latticeTorus(UNEVEN_BOUNDS, -11), ShapeOptions.DEFAULT));

        private static PeriodicLattice closed(NoiseInstance noise, WorldFold fold, double openScale) {
            TranslationLattice translations = PeriodicFold.require(fold).getBlockLattice();
            return PeriodicNoiseSampler.closedLattice(noise.permutations(), noise.xo(), noise.yo(), noise.zo(),
                    translations, periodOf(translations.getX(), X_PERIOD),
                    periodOf(translations.getZ(), Z_PERIOD),
                    openScale);
        }

        private static long periodOf(WrapDomain domain, long period) {
            return domain.isLooped() ? period : PeriodicNoiseSampler.UNBOUNDED_PERIOD;
        }

        private static double sample(PeriodicLattice lattice, double x, double y, double z) {
            return PeriodicNoiseSampler.sample(lattice, x, y, z, NO_Y_SCALE, NO_FUDGE);
        }

        @Test
        void takesThePeriodsItIsHandedUndamped() {
            PeriodicLattice lattice = closed(NoiseInstance.of(SEED), UNEVEN, OPEN_SCALE);
            assertEquals(X_PERIOD, lattice.x().period());
            assertEquals(Z_PERIOD, lattice.z().period());
            assertEquals(1.0, lattice.correction());
            assertEquals(0.0, lattice.anchor());
        }

        @Test
        void agreesAtEveryCopy() {
            Random random = new Random(SEED);
            for (PeriodicFold fold : CLOSED_FOLDS) {
                TranslationLattice translations = fold.getBlockLattice();
                double widthBlocks = translations.getX().domainLength;
                double heightBlocks = translations.getZ().domainLength;
                double skewBlocks = translations.getSkew();
                double[][] copies = {{widthBlocks, 0.0}, {skewBlocks, heightBlocks}, {-skewBlocks, -heightBlocks}};
                for (long worldSeed : WORLD_SEEDS) {
                    PeriodicLattice lattice = closed(NoiseInstance.of(worldSeed), fold, OPEN_SCALE);
                    for (int i = 0; i < LINE_SAMPLES; i++) {
                        double x = blockInDomain(random, translations.getX());
                        double y = sampleY(random);
                        double z = blockInDomain(random, translations.getZ());
                        double base = sample(lattice, x, y, z);
                        for (double[] copy : copies) {
                            double moved = sample(lattice, x + copy[0], y, z + copy[1]);
                            assertEquals(base, moved, () -> "sample(" + x + ", " + y + ", " + z + ") vs its copy "
                                    + copy[0] + ", " + copy[1] + " in " + fold + " with seed " + worldSeed);
                        }
                    }
                }
            }
        }

        @Test
        void scalesTheOpenAxisByTheHandedScale() {
            Random random = new Random(SEED);
            WrapDomain ring = X_ONLY.getBlockLattice().getX();
            WrapDomain open = X_ONLY.getBlockLattice().getZ();
            for (long worldSeed : WORLD_SEEDS) {
                NoiseInstance noise = NoiseInstance.of(worldSeed);
                PeriodicLattice lattice = closed(noise, X_ONLY, OPEN_SCALE);
                PeriodicLattice halved = closed(noise, X_ONLY, OPEN_SCALE / 2.0);
                double min = Double.MAX_VALUE;
                double max = -Double.MAX_VALUE;
                for (int i = 0; i < LINE_SAMPLES; i++) {
                    double x = blockInDomain(random, ring);
                    double y = sampleY(random);
                    double z = lineCoord(random, open, i);
                    double value = sample(lattice, x, y, z);
                    assertEquals(value, sample(halved, x, y, 2.0 * z),
                            () -> "the open axis at z=" + z + " is not read at the handed scale with seed "
                                    + worldSeed);
                    min = Math.min(min, value);
                    max = Math.max(max, value);
                }

                double spread = max - min;
                assertTrue(spread >= MIN_SPREAD,
                        () -> "a closed lattice is flat along the open axis, spread " + spread + " with seed "
                                + worldSeed);
            }
        }
    }

    @Nested
    class Degeneracy {
        @Test
        void outputVariesAlongTheSeamLineAndAroundTheWorld() {
            Random random = new Random(SEED);
            for (PeriodicFold fold : WRAPPED_X) {
                for (long worldSeed : WORLD_SEEDS) {
                    NoiseInstance noise = NoiseInstance.of(worldSeed);
                    for (double scale : SCALES) {
                        double alongSeam = spread(random, noise, fold, scale, true);
                        assertTrue(alongSeam >= MIN_SPREAD,
                                () -> "spread along the seam line is " + alongSeam + " "
                                        + at(fold, worldSeed, scale));

                        double aroundWorld = spread(random, noise, fold, scale, false);
                        assertTrue(aroundWorld >= MIN_SPREAD,
                                () -> "spread around the world is " + aroundWorld + " "
                                        + at(fold, worldSeed, scale));
                    }
                }
            }
        }

        private double spread(Random random, NoiseInstance noise, PeriodicFold fold, double scale,
                boolean alongSeam) {
            double min = Double.MAX_VALUE;
            double max = -Double.MAX_VALUE;
            double y = sampleY(random);
            for (int i = 0; i < LINE_SAMPLES; i++) {
                WrapDomain xDomain = fold.getBlockLattice().getX();
                double x = alongSeam ? xDomain.lowerBound : lineCoord(random, xDomain, i);
                double z = alongSeam ? lineCoord(random, fold.getBlockLattice().getZ(), i) : 5.0;
                double value = noise.sample(fold, scale, x, y, z, 0.0, 0.0);
                min = Math.min(min, value);
                max = Math.max(max, value);
            }
            return max - min;
        }
    }
}
