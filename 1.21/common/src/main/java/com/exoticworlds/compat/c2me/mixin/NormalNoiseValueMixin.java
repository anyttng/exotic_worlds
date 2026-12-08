package com.exoticworlds.compat.c2me.mixin;

import org.spongepowered.asm.mixin.Mixin;

import com.exoticworlds.InjectionTargets;
import com.exoticworlds.accessors.WrappedNormalNoise;
import com.exoticworlds.engine.noise.GenerationFoldContext;
import com.exoticworlds.engine.noise.GenerationFoldContext.Context;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;

import net.minecraft.world.level.levelgen.synth.NormalNoise;

@Mixin(NormalNoise.class)
public class NormalNoiseValueMixin {
    @WrapMethod(method = InjectionTargets.NOISE_GET_VALUE)
    private double exotic_worlds$periodicValue(double x, double y, double z, Operation<Double> original) {
        Context generation = GenerationFoldContext.wrappedContext();
        if (generation == null) {
            return original.call(x, y, z);
        }

        return ((WrappedNormalNoise) (Object) this).exotic_worlds$sampleWrapped(generation, x, y, z);
    }
}
