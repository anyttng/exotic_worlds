package com.exoticworlds.compat.betterend.mixin;

import org.betterx.betterend.noise.OpenSimplexNoise;
import org.betterx.betterend.world.surface.UmbraSurfaceNoiseCondition;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.compat.worldgen.LapNoise;
import com.exoticworlds.compat.worldgen.StandInHolder;
import com.exoticworlds.compat.betterend.BetterEndInjectionTargets;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.engine.noise.GenerationFoldContext;
import com.llamalad7.mixinextras.expression.Definition;
import com.llamalad7.mixinextras.expression.Expression;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalDoubleRef;

@Mixin(UmbraSurfaceNoiseCondition.class)
public class UmbraSurfaceNoiseConditionMixin {
    @Unique
    private static final String GET_DEPTH = "getDepth(II)I";

    @Definition(id = BetterEndInjectionTargets.NOISE_EVAL, method = BetterEndInjectionTargets.NOISE_EVAL_2D)
    @Expression(BetterEndInjectionTargets.X_SCALE_2D)
    @ModifyExpressionValue(method = GET_DEPTH, at = @At(BetterEndInjectionTargets.EXPRESSION))
    private static double exotic_worlds$keepXScale(double scale,
            @Share(BetterEndInjectionTargets.X_SCALE) LocalDoubleRef xScale) {
        xScale.set(scale);
        return scale;
    }

    @Definition(id = BetterEndInjectionTargets.NOISE_EVAL, method = BetterEndInjectionTargets.NOISE_EVAL_2D)
    @Expression(BetterEndInjectionTargets.Z_SCALE_2D)
    @ModifyExpressionValue(method = GET_DEPTH, at = @At(BetterEndInjectionTargets.EXPRESSION))
    private static double exotic_worlds$keepZScale(double scale,
            @Share(BetterEndInjectionTargets.Z_SCALE) LocalDoubleRef zScale) {
        zScale.set(scale);
        return scale;
    }

    @WrapOperation(method = GET_DEPTH, at = @At(value = "INVOKE", target = BetterEndInjectionTargets.NOISE_EVAL_2D))
    private static double exotic_worlds$lapNoise(OpenSimplexNoise noise, double x, double z,
            Operation<Double> original, @Share(BetterEndInjectionTargets.X_SCALE) LocalDoubleRef xScale,
            @Share(BetterEndInjectionTargets.Z_SCALE) LocalDoubleRef zScale) {
        WorldFold fold = GenerationFoldContext.getContext().getWrappedFold();
        return fold == null
                ? original.call(noise, x, z)
                : LapNoise.eval(((StandInHolder) (Object) noise).exotic_worlds$getStandIn(), fold, x, z, xScale.get(),
                        zScale.get());
    }
}
