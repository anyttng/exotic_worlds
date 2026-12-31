package com.exoticworlds.mixin;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.engine.mechanics.ShapeMechanics;
import com.exoticworlds.engine.noise.ContextKeyedCache;
import com.exoticworlds.engine.noise.GenerationFoldContext;
import com.exoticworlds.engine.noise.GenerationFoldContext.Context;
import com.exoticworlds.engine.noise.NoiseConstants;
import com.exoticworlds.engine.noise.ShiftField;

import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.DensityFunctions;
import net.minecraft.world.level.levelgen.synth.NormalNoise;

@Mixin(targets = "net.minecraft.world.level.levelgen.DensityFunctions$ShiftB", priority = 900)
public class DensityFunctionsShiftBMixin {
    @Unique
    private final ContextKeyedCache<ShiftField> exotic_worlds$fields = new ContextKeyedCache<>();

    @Shadow
    @Final
    private DensityFunction.NoiseHolder offsetNoise;

    @Overwrite
    public double compute(DensityFunction.FunctionContext context) {
        Context generation = GenerationFoldContext.wrappedContext();
        if (generation == null) {
            return ((DensityFunctions.ShiftB) (Object) this).compute(context.blockZ(), context.blockX(), 0.0);
        }

        NormalNoise noise = this.offsetNoise.noise();
        if (noise == null) {
            return 0.0;
        }

        WorldFold fold = generation.getFold();
        ShiftField field = this.exotic_worlds$fields.find(fold, generation);
        if (field == null) {
            field = this.exotic_worlds$fields.put(fold, generation,
                    ShapeMechanics.of(fold).getNoise().compileTransposedShift(noise));
        }

        return field.sample(generation, context.blockX(), context.blockZ()) * NoiseConstants.SHIFT_AMPLITUDE_BLOCKS;
    }
}
