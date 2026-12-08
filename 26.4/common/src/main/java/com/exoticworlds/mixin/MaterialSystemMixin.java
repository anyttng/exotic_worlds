package com.exoticworlds.mixin;

import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.exoticworlds.InjectionTargets;
import com.exoticworlds.accessors.FoldSource;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.engine.noise.ContextScaledNoise;
import com.exoticworlds.engine.noise.GenerationFoldContext;
import com.exoticworlds.engine.noise.NoiseConstants;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

import net.minecraft.world.level.levelgen.PositionalRandomFactory;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.densityfunction.DensityFunction;
import net.minecraft.world.level.levelgen.material.MaterialSystem;
import net.minecraft.world.level.levelgen.synth.Noise;

@Mixin(MaterialSystem.class)
public class MaterialSystemMixin implements FoldSource {
    @Unique
    private @Nullable FoldSource exotic_worlds$randomState;

    @Inject(method = "<init>", at = @At("RETURN"))
    private void exotic_worlds$keepRandomState(RandomState randomState, int seaLevel,
            DensityFunction preliminarySurfaceFunction, PositionalRandomFactory noiseRandom, CallbackInfo callback) {
        this.exotic_worlds$randomState = (FoldSource) (Object) randomState;
    }

    @Override
    public @Nullable WorldFold exotic_worlds$getWrappedFold() {
        FoldSource randomState = this.exotic_worlds$randomState;
        return randomState != null ? randomState.exotic_worlds$getWrappedFold() : null;
    }

    @WrapOperation(
            method = {"getSurfaceDepth", "getSurfaceSecondary", "getBand"},
            at = @At(value = "INVOKE", target = InjectionTargets.NOISE_GET))
    private float exotic_worlds$blockPositionNoise(Noise noise, double x, double y, double z, Operation<Float> original) {
        WorldFold fold = GenerationFoldContext.carriedOrBound(this.exotic_worlds$getWrappedFold());
        if (fold == null) {
            return original.call(noise, x, y, z);
        }

        return ContextScaledNoise.sample(fold, noise, NoiseConstants.UNSCALED, x, y, z);
    }
}
