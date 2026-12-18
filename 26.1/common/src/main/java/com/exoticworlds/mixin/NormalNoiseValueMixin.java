package com.exoticworlds.mixin;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;

import com.exoticworlds.accessors.WrappedNormalNoise;
import com.exoticworlds.engine.noise.GenerationFoldContext;
import com.exoticworlds.engine.noise.GenerationFoldContext.Context;
import com.exoticworlds.engine.noise.NoiseConstants;

import net.minecraft.world.level.levelgen.synth.NormalNoise;
import net.minecraft.world.level.levelgen.synth.PerlinNoise;

@Mixin(value = NormalNoise.class, priority = 900)
public class NormalNoiseValueMixin {
    @Shadow
    @Final
    private PerlinNoise first;

    @Shadow
    @Final
    private PerlinNoise second;

    @Shadow
    @Final
    private double valueFactor;

    @Overwrite
    public double getValue(double x, double y, double z) {
        Context generation = GenerationFoldContext.wrappedContext();
        if (generation != null) {
            return ((WrappedNormalNoise) (Object) this).exotic_worlds$sampleWrapped(generation, x, y, z);
        }

        return (this.first.getValue(x, y, z) + this.second.getValue(x * NoiseConstants.SECOND_LAYER_DETUNE,
                y * NoiseConstants.SECOND_LAYER_DETUNE, z * NoiseConstants.SECOND_LAYER_DETUNE)) * this.valueFactor;
    }
}
