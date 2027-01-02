package com.exoticworlds.mixin;

import java.util.Arrays;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

import com.exoticworlds.accessors.NoiseHalfHolder;
import com.exoticworlds.accessors.WrappedPerlinNoise;
import com.exoticworlds.core.feature.noise.NoiseFeature;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.engine.mechanics.ShapeMechanics;
import com.exoticworlds.engine.noise.ContextKeyedCache;
import com.exoticworlds.engine.noise.GenerationFoldContext;
import com.exoticworlds.engine.noise.GenerationFoldContext.Context;
import com.exoticworlds.engine.noise.NoiseConstants;
import com.exoticworlds.engine.noise.NoiseOrigin;
import com.exoticworlds.engine.noise.OctaveField;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;

import it.unimi.dsi.fastutil.doubles.DoubleList;
import net.minecraft.world.level.levelgen.synth.ImprovedNoise;
import net.minecraft.world.level.levelgen.synth.PerlinNoise;

@Mixin(PerlinNoise.class)
public class PerlinNoiseMixin implements NoiseHalfHolder, WrappedPerlinNoise {
    @Unique
    private volatile NoiseOrigin exotic_worlds$noiseOrigin = NoiseOrigin.NONE;

    @Unique
    private volatile boolean exotic_worlds$isSecondHalf;

    @Unique
    private final ContextKeyedCache<OctaveField> exotic_worlds$fields = new ContextKeyedCache<>();

    @Shadow
    @Final
    private ImprovedNoise[] noiseLevels;

    @WrapMethod(method = "getValue(DDDDDZ)D")
    private double exotic_worlds$periodicValue(double x, double y, double z, double yScale, double yFudge,
            boolean shouldUseNoiseOrigin, Operation<Double> original) {
        Context generation = GenerationFoldContext.wrappedContext();
        if (generation == null) {
            return original.call(x, y, z, yScale, yFudge, shouldUseNoiseOrigin);
        }

        return exotic_worlds$getField(generation).sample(x, y, z, yScale, yFudge, shouldUseNoiseOrigin);
    }

    @Override
    public double exotic_worlds$sampleWrapped(Context generation, double x, double y, double z, double yScale,
            double yFudge) {
        return exotic_worlds$getField(generation).sample(x, y, z, yScale, yFudge, false);
    }

    @Unique
    private OctaveField exotic_worlds$getField(Context context) {
        WorldFold fold = context.getFold();
        OctaveField cached = this.exotic_worlds$fields.find(fold, context);
        return cached != null
                ? cached
                : this.exotic_worlds$fields.put(fold, context, ShapeMechanics.of(fold).getNoise()
                        .compileOctaves(context, (PerlinNoise) (Object) this));
    }

    @Override
    public DoubleList exotic_worlds$octaveFactorsAt(WorldFold fold, double declaredScale, double verticalShare) {
        double[] octaveFactors = new double[this.noiseLevels.length];
        Arrays.fill(octaveFactors, NoiseFeature.UNCHANGED);
        NoiseOrigin origin = this.exotic_worlds$noiseOrigin;
        if (origin.noise() == null) {
            return DoubleList.of(octaveFactors);
        }

        boolean isSecondHalf = this.exotic_worlds$isSecondHalf;
        double noiseScale = isSecondHalf ? declaredScale / NoiseConstants.SECOND_LAYER_DETUNE : declaredScale;
        double[] layerFactors = origin.layerFactorsAt(fold, noiseScale, verticalShare);
        int layer = isSecondHalf ? 1 : 0;
        for (int octave = 0; octave < octaveFactors.length; octave++) {
            if (this.noiseLevels[octave] != null) {
                octaveFactors[octave] = layerFactors[layer];
                layer += 2;
            }
        }

        return DoubleList.of(octaveFactors);
    }

    @Override
    public void exotic_worlds$setNoiseOrigin(NoiseOrigin origin, boolean isSecondHalf) {
        this.exotic_worlds$noiseOrigin = origin;
        this.exotic_worlds$isSecondHalf = isSecondHalf;
        this.exotic_worlds$fields.clear();
    }
}
