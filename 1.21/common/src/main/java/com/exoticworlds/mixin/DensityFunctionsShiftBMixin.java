package com.exoticworlds.mixin;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

import com.exoticworlds.accessors.CuboidOctavesHolder;
import com.exoticworlds.core.fold.cuboid.CuboidAtlas;
import com.exoticworlds.engine.noise.ContextScaledNoise;
import com.exoticworlds.engine.noise.DensityFunctionSlotAxes;
import com.exoticworlds.engine.noise.GenerationFoldContext;
import com.exoticworlds.engine.noise.GenerationFoldContext.Context;
import com.exoticworlds.engine.noise.NoiseConstants;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;

import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.synth.NormalNoise;

@Mixin(targets = "net.minecraft.world.level.levelgen.DensityFunctions$ShiftB")
public class DensityFunctionsShiftBMixin {
    @Shadow
    @Final
    private DensityFunction.NoiseHolder offsetNoise;

    @WrapMethod(method = "compute(Lnet/minecraft/world/level/levelgen/DensityFunction$FunctionContext;)D")
    private double exotic_worlds$periodicCompute(DensityFunction.FunctionContext context, Operation<Double> original) {
        Context generation = GenerationFoldContext.wrappedContext();
        if (generation == null) {
            return original.call(context);
        }

        CuboidAtlas atlas = generation.getCuboidAtlasInDefaultFrame();
        NormalNoise noise = this.offsetNoise.noise();
        if (atlas != null && noise != null) {
            try (Context.ScaleScope scope = generation.withScale(NoiseConstants.SHIFT_SCALE)) {
                return ((CuboidOctavesHolder) (Object) noise).exotic_worlds$cuboidOctaves(generation, atlas)
                        .sampleSecond(context.blockX(), 0.0, context.blockZ()) * NoiseConstants.SHIFT_AMPLITUDE_BLOCKS;
            }
        }

        try (Context.BindingScope bindingScope = generation.bind(generation.getFold(), DensityFunctionSlotAxes.SHIFT_B,
                NoiseConstants.SHIFT_SCALE, GenerationFoldContext.UNDECLARED_VERTICAL_SHARE)) {
            return ContextScaledNoise.wrappedValue(generation, this.offsetNoise, context.blockZ(), context.blockX(),
                    0.0) * NoiseConstants.SHIFT_AMPLITUDE_BLOCKS;
        }
    }
}
