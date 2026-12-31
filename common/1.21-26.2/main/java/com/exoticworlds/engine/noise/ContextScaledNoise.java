package com.exoticworlds.engine.noise;

import com.exoticworlds.accessors.WrappedNormalNoise;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.engine.noise.GenerationFoldContext.Context;

import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.synth.NormalNoise;

public final class ContextScaledNoise {
    public static double sample(Context context, DensityFunction.NoiseHolder noise,
            double x, double y, double z, double horizontalScale) {
        try (Context.ScaleScope scope = context.withScale(horizontalScale)) {
            return wrappedValue(context, noise, x, y, z);
        }
    }

    public static double sample(Context context, DensityFunction.NoiseHolder noise,
            double x, double y, double z, double horizontalScale, double verticalShare) {
        try (Context.ScaleScope scope = context.withScale(horizontalScale, verticalShare)) {
            return wrappedValue(context, noise, x, y, z);
        }
    }

    public static double sample(Context context, DensityFunction.NoiseHolder noise,
            double x, double y, double z, double horizontalScale, double vanillaScale, double verticalShare) {
        try (Context.ScaleScope scope = context.withScales(horizontalScale, vanillaScale, verticalShare)) {
            return wrappedValue(context, noise, x, y, z);
        }
    }

    public static double sample(Context context, NormalNoise noise,
            double x, double y, double z, double horizontalScale) {
        try (Context.ScaleScope scope = context.withScale(horizontalScale)) {
            return ((WrappedNormalNoise) (Object) noise).exotic_worlds$sampleWrapped(context, x, y, z);
        }
    }

    public static double wrappedValue(Context context, DensityFunction.NoiseHolder noise, double x, double y,
            double z) {
        NormalNoise normal = noise.noise();
        return normal == null
                ? 0.0
                : ((WrappedNormalNoise) (Object) normal).exotic_worlds$sampleWrapped(context, x, y, z);
    }

    public static double sampleWarped(Context context, DensityFunction.NoiseHolder noise,
            int blockX, double y, int blockZ, double shiftX, double shiftZ, double warpDivisor,
            double horizontalScale, double vanillaScale, double verticalShare) {
        try (Context.ScaleScope scope = context.withScales(horizontalScale, vanillaScale, verticalShare)) {
            return warped(context, noise, blockX, y, blockZ, shiftX, shiftZ, warpDivisor);
        }
    }

    // Bound rather than read: a sample on a thread nothing bound would otherwise write vanilla terrain to disk.
    public static double sampleWrapped(WorldFold fold, SlotAxes axes,
            DensityFunction.NoiseHolder noise,
            double x, double y, double z, double horizontalScale, double vanillaScale, double verticalShare) {
        Context context = GenerationFoldContext.getContext();

        try (Context.BindingScope bindingScope = context.bind(fold, axes, horizontalScale, vanillaScale,
                verticalShare)) {
            return wrappedValue(context, noise, x, y, z);
        }
    }

    public static double sampleWrappedWarped(WorldFold fold, DensityFunction.NoiseHolder noise,
            int blockX, double y, int blockZ, double shiftX, double shiftZ, double warpDivisor,
            double horizontalScale, double vanillaScale, double verticalShare) {
        return sampleWrappedWarped(GenerationFoldContext.getContext(), fold, noise, blockX, y, blockZ,
                shiftX, shiftZ, warpDivisor, horizontalScale, vanillaScale, verticalShare);
    }

    public static double sampleWrappedWarped(Context context, WorldFold fold,
            DensityFunction.NoiseHolder noise, int blockX, double y, int blockZ, double shiftX, double shiftZ,
            double warpDivisor, double horizontalScale, double vanillaScale, double verticalShare) {
        try (Context.BindingScope bindingScope = context.bind(fold, SlotAxes.DEFAULT, horizontalScale, vanillaScale,
                verticalShare)) {
            return warped(context, noise, blockX, y, blockZ, shiftX, shiftZ, warpDivisor);
        }
    }

    private static double warped(Context context, DensityFunction.NoiseHolder noise,
            int blockX, double y, int blockZ, double shiftX, double shiftZ, double warpDivisor) {
        NormalNoise normal = noise.noise();
        return normal == null
                ? 0.0
                : ((WrappedNormalNoise) (Object) normal).exotic_worlds$getField(context).sampleWarped(context, blockX,
                        y, blockZ, shiftX, shiftZ, warpDivisor);
    }

    private ContextScaledNoise() {
    }
}
