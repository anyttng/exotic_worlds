package com.exoticworlds.shape.flat.noise;

import com.exoticworlds.accessors.WrappedNormalNoise;
import com.exoticworlds.engine.noise.DensityFunctionSlotAxes;
import com.exoticworlds.engine.noise.GenerationFoldContext;
import com.exoticworlds.engine.noise.GenerationFoldContext.Context;
import com.exoticworlds.engine.noise.NoiseConstants;
import com.exoticworlds.engine.noise.ShiftField;

import net.minecraft.world.level.levelgen.synth.NormalNoise;

record PeriodicTransposedShift(NormalNoise noise) implements ShiftField {
    @Override
    public double sample(Context context, int blockX, int blockZ) {
        try (Context.BindingScope bindingScope = context.bind(context.getFold(), DensityFunctionSlotAxes.SHIFT_B,
                NoiseConstants.SHIFT_SCALE, GenerationFoldContext.UNDECLARED_VERTICAL_SHARE)) {
            return ((WrappedNormalNoise) (Object) this.noise).exotic_worlds$sampleWrapped(context, blockZ, blockX,
                    0.0);
        }
    }
}
