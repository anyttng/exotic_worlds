package com.exoticworlds.mixin;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.InjectionTargets;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.fold.WorldLoopAttachments;
import com.exoticworlds.engine.noise.FoldedTemperatureCache;
import com.exoticworlds.engine.noise.GenerationFoldContext;
import com.exoticworlds.engine.noise.GenerationFoldContext.Context;
import com.exoticworlds.engine.noise.NoiseConstants;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;

import java.util.function.Supplier;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.synth.PerlinSimplexNoise;

@Mixin(value = Biome.class, priority = 1100)
public class BiomeMixin {
    @Shadow
    @Final
    private static PerlinSimplexNoise FROZEN_TEMPERATURE_NOISE;

    @Unique
    private final ThreadLocal<FoldedTemperatureCache> exotic_worlds$foldedTemperatureCache =
            ThreadLocal.withInitial(FoldedTemperatureCache::new);

    @WrapOperation(
            method = InjectionTargets.BIOME_GET_TEMPERATURE,
            at = @At(value = "INVOKE", target = "Ljava/lang/ThreadLocal;get()Ljava/lang/Object;"),
            require = 0)
    private Object exotic_worlds$temperatureCacheOfBoundFold(ThreadLocal<?> cache, Operation<Object> original) {
        WorldFold fold = GenerationFoldContext.getContext().getWrappedFold();
        if (fold == null) {
            return original.call(cache);
        }

        return this.exotic_worlds$foldedTemperatureCache.get().getTemperaturesUnder(fold);
    }

    @WrapMethod(method = "shouldFreeze(Lnet/minecraft/world/level/LevelReader;Lnet/minecraft/core/BlockPos;Z)Z")
    private boolean exotic_worlds$freezeThroughSeam(
            LevelReader level, BlockPos pos, boolean checkNeighbors, Operation<Boolean> original) {
        return exotic_worlds$boundToLevel(level, () -> original.call(level, pos, checkNeighbors));
    }

    @WrapMethod(method = "shouldSnow(Lnet/minecraft/world/level/LevelReader;Lnet/minecraft/core/BlockPos;)Z")
    private boolean exotic_worlds$snowThroughSeam(LevelReader level, BlockPos pos, Operation<Boolean> original) {
        return exotic_worlds$boundToLevel(level, () -> original.call(level, pos));
    }

    @Unique
    private <T> T exotic_worlds$boundToLevel(LevelReader level, Supplier<T> action) {
        WorldFold fold = WorldLoopAttachments.getNoiseFoldOfReader(level);
        if (fold == null) {
            return action.get();
        }

        return GenerationFoldContext.withFold(fold, action);
    }

    @WrapOperation(
            method = "getHeightAdjustedTemperature",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/biome/Biome$TemperatureModifier;modifyTemperature(Lnet/minecraft/core/BlockPos;F)F"))
    private float exotic_worlds$periodicTemperatureModifier(
            Biome.TemperatureModifier modifier, BlockPos pos, float baseTemperature, Operation<Float> original) {
        if (modifier != Biome.TemperatureModifier.FROZEN) {
            return original.call(modifier, pos, baseTemperature);
        }

        Context generation = GenerationFoldContext.getContext();
        if (generation.getWrappedFold() == null) {
            return original.call(modifier, pos, baseTemperature);
        }

        return exotic_worlds$frozenPatchTemperature(generation, pos, baseTemperature);
    }

    @SuppressWarnings("removal")
    @Unique
    private float exotic_worlds$frozenPatchTemperature(Context generation, BlockPos pos, float baseTemperature) {
        double groundValueLargeVariation;
        try (Context.ScaleScope scope = generation.withScale(NoiseConstants.FROZEN_TEMPERATURE_SCALE)) {
            groundValueLargeVariation = FROZEN_TEMPERATURE_NOISE.getValue(pos.getX(), pos.getZ(), false) * 7.0;
        }

        double groundValueEdgeVariation;
        try (Context.ScaleScope scope = generation.withScale(NoiseConstants.BIOME_INFO_EDGE_SCALE)) {
            groundValueEdgeVariation = Biome.BIOME_INFO_NOISE.getValue(pos.getX(), pos.getZ(), false);
        }

        if (groundValueLargeVariation + groundValueEdgeVariation < 0.3) {
            double groundValueSmallVariation;
            try (Context.ScaleScope scope = generation.withScale(NoiseConstants.BIOME_INFO_PATCH_SCALE)) {
                groundValueSmallVariation = Biome.BIOME_INFO_NOISE.getValue(pos.getX(), pos.getZ(), false);
            }

            if (groundValueSmallVariation < 0.8) {
                return 0.2F;
            }
        }

        return baseTemperature;
    }

    @WrapOperation(
            method = "getHeightAdjustedTemperature",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/levelgen/synth/PerlinSimplexNoise;getValue(DDZ)D"))
    private double exotic_worlds$rawCoordinateHeightNoise(
            PerlinSimplexNoise noise,
            double x,
            double z,
            boolean shouldUseNoiseStart,
            Operation<Double> original,
            @Local(argsOnly = true) BlockPos pos) {
        Context generation = GenerationFoldContext.getContext();
        if (generation.getWrappedFold() == null) {
            return original.call(noise, x, z, shouldUseNoiseStart);
        }

        try (Context.ScaleScope scope = generation.withScale(NoiseConstants.HEIGHT_TEMPERATURE_SCALE)) {
            return original.call(noise, (double) pos.getX(), (double) pos.getZ(), shouldUseNoiseStart);
        }
    }
}
