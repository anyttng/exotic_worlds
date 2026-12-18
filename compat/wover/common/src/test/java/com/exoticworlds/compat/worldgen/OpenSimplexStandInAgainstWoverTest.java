package com.exoticworlds.compat.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Locale;
import java.util.Random;
import java.util.function.DoubleUnaryOperator;
import java.util.function.IntFunction;
import java.util.stream.IntStream;

import org.betterx.wover.math.api.noise.OpenSimplexNoise;
import org.junit.jupiter.api.Test;

class OpenSimplexStandInAgainstWoverTest {
    private static final long SEED = 0x900L;

    private static final int FIELDS = 16;

    private static final int LINES = 32;

    private static final int LINE_SAMPLES = 20000;

    private static final double STEP = 0.01;

    private static final double LINE_SPACING = 3.7;

    private static final double ORIGIN_SPREAD = 1.0E4;

    private static final double TOLERANCE = 0.03;

    private static final int WARP_OCTAVES = 5;

    private static final double QUART_STEP = 0.125;

    private static final int QUART_SAMPLES = 1600;

    private static final int SUM = 0;

    private static final int AXES = 3;

    private static final int FIELDS_3D = 64;

    private interface Field {
        double at(double x, double z);
    }

    @SuppressWarnings("ArrayRecordComponent")
    private record Warp(OpenSimplexNoise[] own, OpenSimplexStandIn[] standIn) {
        static Warp of(Random random) {
            return new Warp(new OpenSimplexNoise[] {new OpenSimplexNoise(random.nextLong()),
                    new OpenSimplexNoise(random.nextLong())},
                    new OpenSimplexStandIn[] {new OpenSimplexStandIn(random.nextLong()),
                            new OpenSimplexStandIn(random.nextLong())});
        }

        Field ownOctave(int octave) {
            return (x, z) -> this.own[(octave - 1) & 1].eval(x * octave, z * octave) / octave;
        }

        Field standInOctave(int octave) {
            return (x, z) -> this.standIn[(octave - 1) & 1].eval(x * octave, z * octave,
                    OpenSimplexStandIn.UNBOUNDED, OpenSimplexStandIn.UNBOUNDED) / octave;
        }

        Field own(int octave) {
            return octave == SUM ? sum(this::ownOctave) : ownOctave(octave);
        }

        Field standIn(int octave) {
            return octave == SUM ? sum(this::standInOctave) : standInOctave(octave);
        }

        private static Field sum(IntFunction<Field> octaves) {
            Field[] fields = IntStream.rangeClosed(1, WARP_OCTAVES).mapToObj(octaves).toArray(Field[]::new);
            return (x, z) -> {
                double result = 0.0;
                for (Field field : fields) {
                    result += field.at(x, z);
                }

                return result;
            };
        }
    }

    private static final class Increments {
        private double squares;

        private double incrementSquares;

        private long samples;

        private long crossings;

        private double length;

        void line(Field field, double originX, double z) {
            double previous = field.at(originX, z);
            for (int sample = 1; sample < QUART_SAMPLES; sample++) {
                double value = field.at(originX + sample * QUART_STEP, z);
                this.squares += value * value;
                this.incrementSquares += (value - previous) * (value - previous);
                this.samples++;
                if ((value > 0.0) != (previous > 0.0)) {
                    this.crossings++;
                }

                previous = value;
            }

            this.length += QUART_SAMPLES * QUART_STEP;
        }

        double deviation() {
            return Math.sqrt(this.squares / this.samples);
        }

        double quartIncrement() {
            return Math.sqrt(this.incrementSquares / this.samples);
        }

        double crossingsPerUnit() {
            return this.crossings / this.length;
        }

        String against(Increments other) {
            return String.format(Locale.ROOT, "spread %.4f / %.4f, crossings per unit %.3f / %.3f, "
                    + "quart increment %.4f / %.4f", deviation(), other.deviation(), crossingsPerUnit(),
                    other.crossingsPerUnit(), quartIncrement(), other.quartIncrement());
        }
    }

    @Test
    void theWarpSumMovesAQuartLikeWorldWeaversOnEveryOctave() {
        Random random = new Random(SEED);
        Increments[] own = new Increments[WARP_OCTAVES + 1];
        Increments[] standIn = new Increments[WARP_OCTAVES + 1];
        for (int octave = SUM; octave <= WARP_OCTAVES; octave++) {
            own[octave] = new Increments();
            standIn[octave] = new Increments();
        }

        for (int field = 0; field < FIELDS; field++) {
            Warp warp = Warp.of(random);
            double originX = random.nextDouble() * ORIGIN_SPREAD;
            double originZ = random.nextDouble() * ORIGIN_SPREAD;
            for (int line = 0; line < LINES; line++) {
                double z = originZ + line * LINE_SPACING;
                for (int octave = SUM; octave <= WARP_OCTAVES; octave++) {
                    own[octave].line(warp.own(octave), originX, z);
                    standIn[octave].line(warp.standIn(octave), originX, z);
                }
            }
        }

        StringBuilder table = new StringBuilder("stand-in / OpenSimplex");
        for (int octave = SUM; octave <= WARP_OCTAVES; octave++) {
            table.append("; ").append(octave == SUM ? "sum" : "octave " + octave).append(": ")
                    .append(standIn[octave].against(own[octave]));
        }

        String readings = table.toString();
        assertEquals(1.0, standIn[SUM].deviation() / own[SUM].deviation(), TOLERANCE, readings);
        assertEquals(1.0, standIn[SUM].quartIncrement() / own[SUM].quartIncrement(), TOLERANCE, readings);
    }

    @Test
    void theStandInSpreadsAndCrossesZeroLikeWorldWeaversOpenSimplex() {
        Random random = new Random(SEED);
        Moments openSimplex = new Moments();
        Moments standIn = new Moments();
        for (int field = 0; field < FIELDS; field++) {
            OpenSimplexNoise reference = new OpenSimplexNoise(random.nextLong());
            OpenSimplexStandIn candidate = new OpenSimplexStandIn(random.nextLong());
            double originX = random.nextDouble() * ORIGIN_SPREAD;
            double originZ = random.nextDouble() * ORIGIN_SPREAD;
            for (int line = 0; line < LINES; line++) {
                double z = originZ + line * LINE_SPACING;
                openSimplex.line(x -> reference.eval(x, z), originX);
                standIn.line(x -> candidate.eval(x, z, OpenSimplexStandIn.UNBOUNDED, OpenSimplexStandIn.UNBOUNDED),
                        originX);
            }
        }

        assertEquals(1.0, standIn.deviation() / openSimplex.deviation(), TOLERANCE,
                "spread: stand-in " + standIn.deviation() + " against OpenSimplex " + openSimplex.deviation());
        assertEquals(1.0, standIn.crossingsPerUnit() / openSimplex.crossingsPerUnit(), TOLERANCE,
                "zero crossings per unit: stand-in " + standIn.crossingsPerUnit() + " against OpenSimplex "
                        + openSimplex.crossingsPerUnit());
    }

    @Test
    void theThreeDimensionalStandInSpreadsAndCrossesZeroLikeOpenSimplexAlongEveryAxis() {
        StringBuilder readings = new StringBuilder("stand-in / OpenSimplex in three dimensions");
        AxisReadings[] axes = IntStream.range(0, AXES).parallel()
                .mapToObj(OpenSimplexStandInAgainstWoverTest::measureAxis)
                .toArray(AxisReadings[]::new);
        for (int axis = 0; axis < axes.length; axis++) {
            Moments standIn = axes[axis].standIn();
            Moments openSimplex = axes[axis].openSimplex();
            readings.append(String.format(Locale.ROOT, "; axis %d: spread %.4f / %.4f, crossings per unit %.4f / %.4f",
                    axis, standIn.deviation(), openSimplex.deviation(), standIn.crossingsPerUnit(),
                    openSimplex.crossingsPerUnit()));
        }

        String message = readings.toString();
        for (AxisReadings axis : axes) {
            assertEquals(1.0, axis.standIn().deviation() / axis.openSimplex().deviation(), TOLERANCE, message);
            assertEquals(1.0, axis.standIn().crossingsPerUnit() / axis.openSimplex().crossingsPerUnit(),
                    TOLERANCE, message);
        }
    }

    private record AxisReadings(Moments openSimplex, Moments standIn) {
    }

    private static AxisReadings measureAxis(int axis) {
        Random random = new Random(SEED + axis);
        Moments openSimplex = new Moments();
        Moments standIn = new Moments();
        for (int field = 0; field < FIELDS_3D; field++) {
            OpenSimplexNoise reference = new OpenSimplexNoise(random.nextLong());
            OpenSimplexStandIn candidate = new OpenSimplexStandIn(random.nextLong());
            double[] origin = {random.nextDouble() * ORIGIN_SPREAD, random.nextDouble() * ORIGIN_SPREAD,
                    random.nextDouble() * ORIGIN_SPREAD};
            for (int line = 0; line < LINES; line++) {
                double[] start = origin.clone();
                start[(axis + 1) % AXES] += line * LINE_SPACING;
                openSimplex.line(t -> reference.eval(at(start, axis, t, 0), at(start, axis, t, 1),
                        at(start, axis, t, 2)), 0.0);
                standIn.line(t -> candidate.eval(at(start, axis, t, 0), at(start, axis, t, 1),
                        at(start, axis, t, 2), OpenSimplexStandIn.UNBOUNDED, OpenSimplexStandIn.UNBOUNDED), 0.0);
            }
        }

        return new AxisReadings(openSimplex, standIn);
    }

    private static double at(double[] start, int along, double t, int axis) {
        return axis == along ? start[axis] + t : start[axis];
    }

    private static final class Moments {
        private double squares;

        private long samples;

        private long crossings;

        private double length;

        void line(DoubleUnaryOperator field, double originX) {
            double previous = field.applyAsDouble(originX);
            for (int sample = 1; sample < LINE_SAMPLES; sample++) {
                double value = field.applyAsDouble(originX + sample * STEP);
                this.squares += value * value;
                this.samples++;
                if ((value > 0.0) != (previous > 0.0)) {
                    this.crossings++;
                }

                previous = value;
            }

            this.length += LINE_SAMPLES * STEP;
        }

        double deviation() {
            return Math.sqrt(this.squares / this.samples);
        }

        double crossingsPerUnit() {
            return this.crossings / this.length;
        }
    }
}
