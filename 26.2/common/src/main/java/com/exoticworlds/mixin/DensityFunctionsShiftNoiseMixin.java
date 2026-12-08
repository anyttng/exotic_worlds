package com.exoticworlds.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;

import com.exoticworlds.engine.noise.ContextScaledNoise;
import com.exoticworlds.engine.noise.GenerationFoldContext;
import com.exoticworlds.engine.noise.GenerationFoldContext.Context;
import com.exoticworlds.engine.noise.NoiseConstants;
import com.exoticworlds.engine.noise.SlotAxes;

import net.minecraft.world.level.levelgen.DensityFunction;

@Mixin(targets = "net.minecraft.world.level.levelgen.DensityFunctions$ShiftNoise", priority = 900)
public interface DensityFunctionsShiftNoiseMixin {
    @Shadow
    DensityFunction.NoiseHolder offsetNoise();

    @Overwrite
    default double compute(double localX, double localY, double localZ) {
        Context generation = GenerationFoldContext.wrappedContext();
        if (generation == null) {
            return this.offsetNoise().getValue(localX * NoiseConstants.SHIFT_SCALE, localY * NoiseConstants.SHIFT_SCALE,
                    localZ * NoiseConstants.SHIFT_SCALE) * NoiseConstants.SHIFT_AMPLITUDE_BLOCKS;
        }

        SlotAxes axes = generation.getSlotAxes();

        double sample = ContextScaledNoise.sample(generation, this.offsetNoise(),
                axes.x().samplerInput(localX, NoiseConstants.SHIFT_SCALE),
                axes.y().samplerInput(localY, NoiseConstants.SHIFT_SCALE),
                axes.z().samplerInput(localZ, NoiseConstants.SHIFT_SCALE),
                NoiseConstants.SHIFT_SCALE);

        return sample * NoiseConstants.SHIFT_AMPLITUDE_BLOCKS;
    }
}
