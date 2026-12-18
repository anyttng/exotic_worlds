package com.exoticworlds.mixin;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;

import com.exoticworlds.accessors.CuboidOctavesHolder;
import com.exoticworlds.core.fold.cuboid.CuboidAtlas;
import com.exoticworlds.engine.noise.ContextScaledNoise;
import com.exoticworlds.engine.noise.DensityFunctionSlotAxes;
import com.exoticworlds.engine.noise.GenerationFoldContext;
import com.exoticworlds.engine.noise.GenerationFoldContext.Context;
import com.exoticworlds.engine.noise.NoiseConstants;

import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.DensityFunctions;
import net.minecraft.world.level.levelgen.synth.NormalNoise;

@Mixin(targets = "net.minecraft.world.level.levelgen.DensityFunctions$ShiftB", priority = 900)
public class DensityFunctionsShiftBMixin {
    @Shadow
    @Final
    private DensityFunction.NoiseHolder offsetNoise;

    @Overwrite
    public double compute(DensityFunction.FunctionContext context) {
        Context generation = GenerationFoldContext.wrappedContext();
        if (generation == null) {
            return ((DensityFunctions.ShiftB) (Object) this).compute(context.blockZ(), context.blockX(), 0.0);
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
