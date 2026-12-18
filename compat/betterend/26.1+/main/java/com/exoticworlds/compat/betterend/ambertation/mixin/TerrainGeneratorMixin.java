package com.exoticworlds.compat.betterend.ambertation.mixin;

import org.betterx.betterend.noise.OpenSimplexNoise;
import org.betterx.betterend.world.generator.TerrainGenerator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.compat.betterend.BetterEndInjectionTargets;
import com.exoticworlds.compat.betterend.EndTerrainLap;
import com.exoticworlds.compat.betterend.EndTerrainNoise;
import com.exoticworlds.compat.worldgen.StandInHolder;
import com.exoticworlds.engine.noise.GenerationFoldContext;
import com.llamalad7.mixinextras.expression.Definition;
import com.llamalad7.mixinextras.expression.Expression;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalDoubleRef;

@Mixin(TerrainGenerator.class)
public class TerrainGeneratorMixin {
    @Unique
    private static final String COLUMN_DENSITY = "computeColumnDensity";

    @Unique
    private static final int SCALE_XZ = 2;

    @WrapMethod(method = COLUMN_DENSITY)
    private static void exotic_worlds$fillOnLap(double[] buffer, int posX, int posZ, int scaleXZ, int scaleY,
            int maxHeight, Operation<Void> original) {
        EndTerrainLap lap = EndTerrainLap.getCurrent();
        if (lap == null) {
            original.call(buffer, posX, posZ, scaleXZ, scaleY, maxHeight);
            return;
        }

        GenerationFoldContext.Context context = GenerationFoldContext.getContext();
        try (GenerationFoldContext.Context.FoldScope _ = context.withFold(lap.getFold())) {
            original.call(buffer, lap.foldX(posX, posZ), lap.foldZ(posZ), scaleXZ, scaleY, maxHeight);
        }
    }

    @Definition(id = BetterEndInjectionTargets.NOISE_EVAL,
            method = {BetterEndInjectionTargets.NOISE_EVAL_2D, BetterEndInjectionTargets.NOISE_EVAL_3D})
    @Expression({BetterEndInjectionTargets.X_SCALE_2D, BetterEndInjectionTargets.X_SCALE_3D})
    @ModifyExpressionValue(method = COLUMN_DENSITY, at = @At(BetterEndInjectionTargets.EXPRESSION))
    private static double exotic_worlds$keepXScale(double scale,
            @Share(BetterEndInjectionTargets.X_SCALE) LocalDoubleRef xScale) {
        xScale.set(scale);
        return scale;
    }

    @Definition(id = BetterEndInjectionTargets.NOISE_EVAL,
            method = {BetterEndInjectionTargets.NOISE_EVAL_2D, BetterEndInjectionTargets.NOISE_EVAL_3D})
    @Expression({BetterEndInjectionTargets.Z_SCALE_2D, BetterEndInjectionTargets.Z_SCALE_3D})
    @ModifyExpressionValue(method = COLUMN_DENSITY, at = @At(BetterEndInjectionTargets.EXPRESSION))
    private static double exotic_worlds$keepZScale(double scale,
            @Share(BetterEndInjectionTargets.Z_SCALE) LocalDoubleRef zScale) {
        zScale.set(scale);
        return scale;
    }

    @WrapOperation(method = COLUMN_DENSITY, at = @At(value = "INVOKE", target = BetterEndInjectionTargets.NOISE_EVAL_2D))
    private static double exotic_worlds$lapWarp(OpenSimplexNoise noise, double x, double z, Operation<Double> original,
            @Local(argsOnly = true, ordinal = SCALE_XZ) int scaleXZ,
            @Share(BetterEndInjectionTargets.X_SCALE) LocalDoubleRef xScale,
            @Share(BetterEndInjectionTargets.Z_SCALE) LocalDoubleRef zScale) {
        EndTerrainLap lap = EndTerrainLap.getCurrent();
        return lap == null
                ? original.call(noise, x, z)
                : EndTerrainNoise.samplePlane(((StandInHolder) (Object) noise).exotic_worlds$getStandIn(), lap, x, z,
                        xScale.get(), zScale.get(), scaleXZ);
    }

    @WrapOperation(method = COLUMN_DENSITY, at = @At(value = "INVOKE", target = BetterEndInjectionTargets.NOISE_EVAL_3D))
    private static double exotic_worlds$lapDetail(OpenSimplexNoise noise, double x, double y, double z,
            Operation<Double> original, @Share(BetterEndInjectionTargets.X_SCALE) LocalDoubleRef xScale,
            @Share(BetterEndInjectionTargets.Z_SCALE) LocalDoubleRef zScale) {
        EndTerrainLap lap = EndTerrainLap.getCurrent();
        return lap == null
                ? original.call(noise, x, y, z)
                : EndTerrainNoise.sampleVolume(((StandInHolder) (Object) noise).exotic_worlds$getStandIn(), lap, x, y,
                        z, xScale.get(), zScale.get());
    }
}
