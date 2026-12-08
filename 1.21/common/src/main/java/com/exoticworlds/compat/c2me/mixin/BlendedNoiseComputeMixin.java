package com.exoticworlds.compat.c2me.mixin;

import org.spongepowered.asm.mixin.Mixin;

import com.exoticworlds.InjectionTargets;
import com.exoticworlds.accessors.WrappedBlendedNoise;
import com.exoticworlds.engine.noise.GenerationFoldContext;
import com.exoticworlds.engine.noise.GenerationFoldContext.Context;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;

import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.synth.BlendedNoise;

@Mixin(BlendedNoise.class)
public class BlendedNoiseComputeMixin {
    @WrapMethod(method = InjectionTargets.DENSITY_FUNCTION_OVERRIDE_COMPUTE)
    private double exotic_worlds$periodicCompute(DensityFunction.FunctionContext context, Operation<Double> original) {
        Context generation = GenerationFoldContext.wrappedContext();
        if (generation == null) {
            return original.call(context);
        }

        return ((WrappedBlendedNoise) (Object) this).exotic_worlds$sampleWrapped(generation, context);
    }
}
