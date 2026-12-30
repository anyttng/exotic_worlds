package com.exoticworlds.shape.feature.compactbiomes;

import java.util.function.DoubleSupplier;

import com.exoticworlds.accessors.ClimateCompressionCache;
import com.exoticworlds.core.feature.NoiseMoment;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.engine.noise.ClimateScaleCompression;
import com.exoticworlds.shape.flat.noise.LapCompression;

import it.unimi.dsi.fastutil.doubles.DoubleList;
import net.minecraft.core.Holder;
import net.minecraft.world.level.levelgen.synth.NormalNoise;

public final class ClimateCompression {
    private static final double LN_2 = Math.log(2.0);

    public record Resolved(WorldFold fold, double baseScale, double verticalShare, DoubleList factors) {
        boolean isCovering(WorldFold fold, double baseScale, double verticalShare) {
            return this.fold == fold && this.baseScale == baseScale && this.verticalShare == verticalShare;
        }
    }

    public static DoubleList resolve(ClimateCompressionCache cache, WorldFold fold, double baseScale,
            double verticalShare) {
        Resolved resolved = cache.exotic_worlds$getClimateCompression();
        if (resolved == null || !resolved.isCovering(fold, baseScale, verticalShare)) {
            resolved = new Resolved(fold, baseScale, verticalShare,
                    cache.exotic_worlds$octaveFactorsAt(fold, baseScale, verticalShare));
            cache.exotic_worlds$setClimateCompression(resolved);
        }

        return resolved.factors();
    }

    public static double[] layerFactors(NoiseMoment moment, boolean isClimateField) {
        DoubleList layerFrequencies = moment.layerFrequencies();
        double[] factors = new double[layerFrequencies.size()];
        for (int layer = 0; layer < factors.length; layer++) {
            factors[layer] = factor(moment.fold(), isClimateField, moment.noise(),
                    moment.xzScale() * detuneOf(layerFrequencies.getDouble(layer)), moment.verticalShare());
        }

        return factors;
    }

    public static double factor(WorldFold fold, boolean isClimateField, DoubleList amplitudes,
            double lowestFreqInputFactor, double baseScale, double verticalShare) {
        return factor(fold, isClimateField, verticalShare,
                () -> LapCompression.fitted(fold, amplitudes, lowestFreqInputFactor, baseScale));
    }

    public static double factor(WorldFold fold, boolean isClimateField, double verticalShare, DoubleSupplier fitted) {
        ClimateScale scale = fold.getOptions().get(CompactBiomes.FEATURE.getOption());
        if (scale.mode() == ClimateScale.Mode.OFF
                || !LapCompression.isCompressible(fold, verticalShare)) {
            return ClimateScaleCompression.NO_COMPRESSION;
        }

        if (scale.isFixed() && !isClimateField) {
            return ClimateScaleCompression.NO_COMPRESSION;
        }

        if (scale.mode() == ClimateScale.Mode.CUSTOM) {
            return scale.factor();
        }

        double fit = fitted.getAsDouble();
        return scale.mode() == ClimateScale.Mode.STRONG
                ? Math.max(fit, ClimateScale.STRONG_FACTOR)
                : fit;
    }

    public static double factor(WorldFold fold, boolean isClimateField, Holder<NormalNoise.NoiseParameters> noise,
            double baseScale, double verticalShare) {
        NormalNoise.NoiseParameters parameters = noise.value();
        return factor(fold, isClimateField, parameters.amplitudes(), Math.pow(2.0, parameters.firstOctave()),
                baseScale, verticalShare);
    }

    private static double detuneOf(double frequency) {
        return frequency / Math.pow(2.0, (double) Math.round(Math.log(frequency) / LN_2));
    }

    private ClimateCompression() {
    }
}
