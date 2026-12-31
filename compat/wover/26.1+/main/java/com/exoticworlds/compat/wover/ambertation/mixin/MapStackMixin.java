package com.exoticworlds.compat.wover.ambertation.mixin;

import java.util.List;

import de.ambertation.wover.generator.api.biomesource.WoverBiomePicker;
import de.ambertation.wover.generator.api.map.BiomeMap;
import de.ambertation.wover.generator.api.map.MapBuilderFunction;
import de.ambertation.wover.generator.impl.map.MapStack;
import org.slf4j.Logger;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.mojang.logging.LogUtils;
import com.exoticworlds.compat.worldgen.LapNoise;
import com.exoticworlds.compat.worldgen.OpenSimplexStandIn;
import com.exoticworlds.compat.wover.LapMap;
import com.exoticworlds.compat.wover.LapMapStack;
import com.exoticworlds.compat.wover.LapMapStackMemo;
import com.exoticworlds.compat.wover.StackLayers;
import com.exoticworlds.compat.wover.WoverInjectionTargets;
import com.exoticworlds.compat.wover.ambertation.PickableBiomeTraits;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.engine.noise.GenerationFoldContext;
import com.llamalad7.mixinextras.expression.Definition;
import com.llamalad7.mixinextras.expression.Expression;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalDoubleRef;
import com.uber.nullaway.annotations.Initializer;

@Mixin(MapStack.class)
public class MapStackMixin {
    @Unique
    private static final String LAYER_RATE = "layerRate";

    @Shadow
    @Final
    private BiomeMap[] maps;

    @Unique
    private static final Logger exotic_worlds$LOGGER = LogUtils.getLogger();

    @Unique
    private final StackLayers<WoverBiomePicker.PickableBiome> exotic_worlds$stackLayers = new StackLayers<>(
            map -> exotic_worlds$LOGGER.warn("[ew/wover-compat] stack_unclosed map={}", map.getName()));

    @Unique
    private OpenSimplexStandIn exotic_worlds$layerNoise;

    @Unique
    private final LapMapStackMemo<WoverBiomePicker.PickableBiome> exotic_worlds$lapStacks = new LapMapStackMemo<>();

    @Initializer
    @Inject(method = "<init>", at = @At("RETURN"))
    private void exotic_worlds$buildLayerNoise(long seed, int size, WoverBiomePicker picker, int mapHeight,
            int worldHeight, MapBuilderFunction mapConstructor, CallbackInfo ci) {
        this.exotic_worlds$layerNoise = new OpenSimplexStandIn(seed);
    }

    @Inject(method = "getBiome", at = @At("HEAD"))
    private void exotic_worlds$bindLapStack(double x, double y, double z,
            CallbackInfoReturnable<WoverBiomePicker.PickableBiome> cir) {
        WorldFold fold = GenerationFoldContext.getContext().getWrappedFold();
        if (fold != null) {
            this.exotic_worlds$lapStacks.ensureCovering(fold, this::exotic_worlds$buildLapStack);
        }
    }

    @Definition(id = "x", local = @Local(type = double.class, argsOnly = true, ordinal = 0))
    @Expression("x * @(?)")
    @ModifyExpressionValue(method = "getBiome", at = @At("MIXINEXTRAS:EXPRESSION"))
    private double exotic_worlds$keepLayerRate(double rate, @Share(LAYER_RATE) LocalDoubleRef layerRate) {
        layerRate.set(rate);
        return rate;
    }

    @WrapOperation(method = "getBiome", at = @At(value = "INVOKE", target = WoverInjectionTargets.ORIGINAL_NOISE_EVAL_2D))
    private double exotic_worlds$lapLayerNoise(@Coerce Object noise, double x, double z, Operation<Double> original,
            @Share(LAYER_RATE) LocalDoubleRef layerRate) {
        WorldFold fold = GenerationFoldContext.getContext().getWrappedFold();
        return fold == null
                ? original.call(noise, x, z)
                : LapNoise.eval(this.exotic_worlds$layerNoise, fold, x, z, layerRate.get(), layerRate.get());
    }

    @Unique
    private LapMapStack<WoverBiomePicker.PickableBiome> exotic_worlds$buildLapStack(WorldFold fold) {
        return new LapMapStack<>(fold, exotic_worlds$layers(fold), PickableBiomeTraits::isVertical);
    }

    @Unique
    private List<LapMap<WoverBiomePicker.PickableBiome>> exotic_worlds$layers(WorldFold fold) {
        return this.exotic_worlds$stackLayers.of(this.maps, fold);
    }
}
