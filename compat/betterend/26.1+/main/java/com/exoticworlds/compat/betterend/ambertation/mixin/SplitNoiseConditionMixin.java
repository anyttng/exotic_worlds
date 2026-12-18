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
import com.llamalad7.mixinextras.expression.Definition;
import com.llamalad7.mixinextras.expression.Expression;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalDoubleRef;

@Mixin(SplitNoiseCondition.class)
public class SplitNoiseConditionMixin {
    @Definition(id = BetterEndInjectionTargets.NOISE_EVAL, method = BetterEndInjectionTargets.NOISE_EVAL_2D)
    @Expression(BetterEndInjectionTargets.X_SCALE_2D)
    @ModifyExpressionValue(
            method = {WoverInjectionTargets.SURFACE_RULES_GET_NUMBER,
                    BetterEndLineInjectionTargets.AMBERTATION_SPLIT_NOISE_READ},
            at = @At(BetterEndInjectionTargets.EXPRESSION))
    private double exotic_worlds$keepXScale(double scale,
            @Share(BetterEndInjectionTargets.X_SCALE) LocalDoubleRef xScale) {
        xScale.set(scale);
        return scale;
    }

    @Definition(id = BetterEndInjectionTargets.NOISE_EVAL, method = BetterEndInjectionTargets.NOISE_EVAL_2D)
    @Expression(BetterEndInjectionTargets.Z_SCALE_2D)
    @ModifyExpressionValue(
            method = {WoverInjectionTargets.SURFACE_RULES_GET_NUMBER,
                    BetterEndLineInjectionTargets.AMBERTATION_SPLIT_NOISE_READ},
            at = @At(BetterEndInjectionTargets.EXPRESSION))
    private double exotic_worlds$keepZScale(double scale,
            @Share(BetterEndInjectionTargets.Z_SCALE) LocalDoubleRef zScale) {
        zScale.set(scale);
        return scale;
    }

    @WrapOperation(
            method = {WoverInjectionTargets.SURFACE_RULES_GET_NUMBER,
                    BetterEndLineInjectionTargets.AMBERTATION_SPLIT_NOISE_READ},
            at = @At(value = "INVOKE", target = BetterEndInjectionTargets.NOISE_EVAL_2D))
    private double exotic_worlds$lapNoise(OpenSimplexNoise noise, double x, double z, Operation<Double> original,
            @Share(BetterEndInjectionTargets.X_SCALE) LocalDoubleRef xScale,
            @Share(BetterEndInjectionTargets.Z_SCALE) LocalDoubleRef zScale) {
        WorldFold fold = GenerationFoldContext.getContext().getWrappedFold();
        return fold == null
                ? original.call(noise, x, z)
                : BetterEndSurfaceNoise.eval(noise, fold, x, z, xScale.get(), zScale.get());
    }
}
