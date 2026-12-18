package com.exoticworlds.compat.betterend.betterx.mixin;

import org.betterx.betterend.noise.OpenSimplexNoise;
import org.betterx.betterend.world.features.terrain.caves.TunelCaveFeature;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.compat.worldgen.LapNoise;
import com.exoticworlds.compat.worldgen.OpenSimplexStandIn;
import com.exoticworlds.compat.worldgen.StandInHolder;
import com.exoticworlds.compat.betterend.BetterEndInjectionTargets;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.fold.WorldLoopAttachments;
import com.llamalad7.mixinextras.expression.Definition;
import com.llamalad7.mixinextras.expression.Expression;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalDoubleRef;

import net.minecraft.world.level.WorldGenLevel;

@Mixin(TunelCaveFeature.class)
public class TunelCaveFeatureMixin {
    @Unique
    private static final String CARVE_COLUMN = "lambda$generate$0";

    @Definition(id = BetterEndInjectionTargets.NOISE_EVAL,
            method = {BetterEndInjectionTargets.NOISE_EVAL_2D, BetterEndInjectionTargets.NOISE_EVAL_3D})
    @Expression({BetterEndInjectionTargets.X_SCALE_2D, BetterEndInjectionTargets.X_SCALE_3D})
    @ModifyExpressionValue(method = CARVE_COLUMN, at = @At(BetterEndInjectionTargets.EXPRESSION))
    private double exotic_worlds$keepXScale(double scale,
            @Share(BetterEndInjectionTargets.X_SCALE) LocalDoubleRef xScale) {
        xScale.set(scale);
        return scale;
    }

    @Definition(id = BetterEndInjectionTargets.NOISE_EVAL,
            method = {BetterEndInjectionTargets.NOISE_EVAL_2D, BetterEndInjectionTargets.NOISE_EVAL_3D})
    @Expression({BetterEndInjectionTargets.Z_SCALE_2D, BetterEndInjectionTargets.Z_SCALE_3D})
    @ModifyExpressionValue(method = CARVE_COLUMN, at = @At(BetterEndInjectionTargets.EXPRESSION))
    private double exotic_worlds$keepZScale(double scale,
            @Share(BetterEndInjectionTargets.Z_SCALE) LocalDoubleRef zScale) {
        zScale.set(scale);
        return scale;
    }

    @WrapOperation(method = CARVE_COLUMN, at = @At(value = "INVOKE", target = BetterEndInjectionTargets.NOISE_EVAL_3D))
    private double exotic_worlds$lapNoise3d(OpenSimplexNoise noise, double x, double y, double z,
            Operation<Double> original, @Local(argsOnly = true) WorldGenLevel world,
            @Share(BetterEndInjectionTargets.X_SCALE) LocalDoubleRef xScale,
            @Share(BetterEndInjectionTargets.Z_SCALE) LocalDoubleRef zScale) {
        WorldFold fold = exotic_worlds$getFold(world);
        return fold == null
                ? original.call(noise, x, y, z)
                : LapNoise.eval(exotic_worlds$standIn(noise), fold, x, y, z, xScale.get(), zScale.get());
    }

    @WrapOperation(method = CARVE_COLUMN, at = @At(value = "INVOKE", target = BetterEndInjectionTargets.NOISE_EVAL_2D))
    private double exotic_worlds$lapNoise2d(OpenSimplexNoise noise, double x, double z, Operation<Double> original,
            @Local(argsOnly = true) WorldGenLevel world,
            @Share(BetterEndInjectionTargets.X_SCALE) LocalDoubleRef xScale,
            @Share(BetterEndInjectionTargets.Z_SCALE) LocalDoubleRef zScale) {
        WorldFold fold = exotic_worlds$getFold(world);
        return fold == null
                ? original.call(noise, x, z)
                : LapNoise.eval(exotic_worlds$standIn(noise), fold, x, z, xScale.get(), zScale.get());
    }

    // The columns run on ForkJoin threads, where GenerationFoldContext holds no fold.
    @Unique
    private static @Nullable WorldFold exotic_worlds$getFold(WorldGenLevel world) {
        return WorldLoopAttachments.getWrappedFold(world.getLevel());
    }

    @Unique
    private static OpenSimplexStandIn exotic_worlds$standIn(OpenSimplexNoise noise) {
        return ((StandInHolder) (Object) noise).exotic_worlds$getStandIn();
    }
}
