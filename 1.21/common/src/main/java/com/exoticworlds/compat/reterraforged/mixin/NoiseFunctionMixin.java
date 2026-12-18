package com.exoticworlds.compat.reterraforged.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.exoticworlds.compat.reterraforged.ReTerraForgedInjectionTargets;
import com.exoticworlds.compat.worldgen.terraforged.RtfEntry;
import com.exoticworlds.compat.worldgen.terraforged.RtfLap;
import com.exoticworlds.core.fold.WorldFold;

import raccoonman.reterraforged.world.worldgen.densityfunction.NoiseFunction;
import raccoonman.reterraforged.world.worldgen.noise.module.Noise;

@Mixin(NoiseFunction.class)
public abstract class NoiseFunctionMixin {
    @WrapOperation(method = {ReTerraForgedInjectionTargets.COMPUTE, ReTerraForgedInjectionTargets.COMPUTE_INTERMEDIARY},
            at = @At(value = "INVOKE", target = ReTerraForgedInjectionTargets.NOISE_COMPUTE, remap = false))
    private float exotic_worlds$bindLap(Noise noise, float x, float z, int seed, Operation<Float> original) {
        WorldFold fold = RtfEntry.getGenerationFold();
        if (fold == null) {
            return original.call(noise, x, z, seed);
        }

        try (RtfLap.Frame.Scope lap = RtfLap.getFrame().bind(fold)) {
            return original.call(noise, RtfEntry.foldX(fold, x, z), RtfEntry.foldZ(fold, z), seed);
        }
    }
}
