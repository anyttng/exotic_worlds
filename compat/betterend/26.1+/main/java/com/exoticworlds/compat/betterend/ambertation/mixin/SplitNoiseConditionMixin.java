package com.exoticworlds.compat.betterend.ambertation.mixin;

import org.betterx.betterend.noise.OpenSimplexNoise;
import org.betterx.betterend.world.surface.SplitNoiseCondition;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.compat.betterend.BetterEndInjectionTargets;
import com.exoticworlds.compat.betterend.BetterEndLineInjectionTargets;
import com.exoticworlds.compat.betterend.BetterEndSurfaceNoise;
import com.exoticworlds.compat.wover.WoverInjectionTargets;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.engine.noise.GenerationFoldContext;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

@Mixin(SplitNoiseCondition.class)
public class SplitNoiseConditionMixin {
    @WrapOperation(
            method = {WoverInjectionTargets.SURFACE_RULES_GET_NUMBER,
                    BetterEndLineInjectionTargets.AMBERTATION_SPLIT_NOISE_READ},
            at = @At(value = "INVOKE", target = BetterEndInjectionTargets.NOISE_EVAL_2D))
    private double exotic_worlds$lapNoise(OpenSimplexNoise noise, double x, double z, Operation<Double> original) {
        WorldFold fold = GenerationFoldContext.getContext().getWrappedFold();
        return fold == null
                ? original.call(noise, x, z)
                : BetterEndSurfaceNoise.split(noise, fold, x, z);
    }
}
