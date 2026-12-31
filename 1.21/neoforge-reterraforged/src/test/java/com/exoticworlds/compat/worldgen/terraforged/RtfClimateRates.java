package com.exoticworlds.compat.worldgen.terraforged;

import java.lang.reflect.Field;
import java.util.Random;
import java.util.function.DoubleUnaryOperator;

import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.synth.ImprovedNoise;
import raccoonman.reterraforged.world.worldgen.cell.climate.ClimateModule;
import raccoonman.reterraforged.world.worldgen.noise.module.Noise;

record RtfClimateRates(double lattice, double temperature, double moistureX, double moistureZ) {
    static final long SAMPLE_SEED = 0x51A7L;

    static final int LAG_SAMPLES = 20_000;

    static final double SPREAD = 4096.0;
    static final double HALF = 0.5;

    private static final int LATTICE_SEED = 1000;
    private static final double LATTICE_LAG_STEP = 0.01;
    private static final double LATTICE_MAX_LAG = 3.0;
    private static final double CELL_LAG_STEP = 0.05;
    private static final double CELL_MAX_LAG = 40.0;
    private static final int COARSE_STEPS = 8;
    private static final double PLANE_STRIDE = 0.618;
    private static final double PLANE_SPAN = 64.0;

    private interface Sampled {
        double at(double x, double z);
    }

    record Sample(ImprovedNoise noise, Noise temperatureNoise, Noise moistureNoise, RtfClimateScales scales) {
        static Sample of(int seed, ClimateModule module, RtfClimateScales scales) throws ReflectiveOperationException {
            ImprovedNoise noise = new ImprovedNoise(RandomSource.create(LATTICE_SEED + seed));
            return new Sample(noise, readNoise(module, "temperature"), readNoise(module, "moisture"), scales);
        }

        RtfClimateRates measure() {
            double lattice = halfLag((x, z) -> this.noise.noise(x, (Math.floor(z) * PLANE_STRIDE) % PLANE_SPAN, z), true,
                    LATTICE_LAG_STEP, LATTICE_MAX_LAG);
            double temperature = halfLag((x, z) -> this.temperatureNoise.compute((float) x, (float) z, 0), false,
                    CELL_LAG_STEP, CELL_MAX_LAG) / this.scales.exotic_worlds$getTemperatureScale();
            double moistureX = halfLag((x, z) -> this.moistureNoise.compute((float) x, (float) z, 0), true,
                    CELL_LAG_STEP, CELL_MAX_LAG) / this.scales.exotic_worlds$getMoistureScale();
            double moistureZ = halfLag((x, z) -> this.moistureNoise.compute((float) x, (float) z, 0), false,
                    CELL_LAG_STEP, CELL_MAX_LAG) / this.scales.exotic_worlds$getMoistureScale();
            return new RtfClimateRates(lattice, temperature, moistureX, moistureZ);
        }
    }

    private static Noise readNoise(ClimateModule module, String name) throws ReflectiveOperationException {
        Field field = ClimateModule.class.getDeclaredField(name);
        field.setAccessible(true);
        return (Noise) field.get(module);
    }

    private static double halfLag(Sampled field, boolean isAlongX, double step, double maxLag) {
        Random random = new Random(SAMPLE_SEED);
        double[] xs = new double[LAG_SAMPLES];
        double[] zs = new double[LAG_SAMPLES];
        double[] base = new double[LAG_SAMPLES];
        double sum = 0.0;
        for (int i = 0; i < LAG_SAMPLES; i++) {
            xs[i] = random.nextDouble() * SPREAD;
            zs[i] = random.nextDouble() * SPREAD;
            base[i] = field.at(xs[i], zs[i]);
            sum += base[i];
        }

        double fieldMean = sum / LAG_SAMPLES;
        double variance = 0.0;
        for (double value : base) {
            variance += (value - fieldMean) * (value - fieldMean);
        }

        double fieldVariance = variance;
        DoubleUnaryOperator correlationAt = lag -> {
            double covariance = 0.0;
            for (int i = 0; i < LAG_SAMPLES; i++) {
                double x = isAlongX ? xs[i] + lag : xs[i];
                double z = isAlongX ? zs[i] : zs[i] + lag;
                covariance += (base[i] - fieldMean) * (field.at(x, z) - fieldMean);
            }

            return covariance / fieldVariance;
        };

        int steps = (int) Math.round(maxLag / step);
        int start = 0;
        double previousCorrelation = 1.0;
        for (int coarse = COARSE_STEPS; coarse <= steps; coarse += COARSE_STEPS) {
            double correlation = correlationAt.applyAsDouble(coarse * step);
            if (correlation <= HALF) {
                break;
            }

            start = coarse;
            previousCorrelation = correlation;
        }

        for (int index = start + 1; index <= steps; index++) {
            double correlation = correlationAt.applyAsDouble(index * step);
            if (correlation <= HALF) {
                return (index - 1 + (previousCorrelation - HALF) / (previousCorrelation - correlation)) * step;
            }

            previousCorrelation = correlation;
        }

        throw new AssertionError("the correlation never fell to one half within " + maxLag + " cells");
    }
}
