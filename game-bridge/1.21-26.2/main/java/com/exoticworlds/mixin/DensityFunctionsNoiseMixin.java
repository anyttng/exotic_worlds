package com.exoticworlds.mixin;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;

import com.exoticworlds.engine.noise.ContextScaledNoise;
import com.exoticworlds.engine.noise.GenerationFoldContext;
import com.exoticworlds.engine.noise.GenerationFoldContext.Context;
import com.exoticworlds.engine.noise.NoiseScaleLadder;

import net.minecraft.world.level.levelgen.DensityFunction;

@Mixin(targets = "net.minecraft.world.level.levelgen.DensityFunctions$Noise", priority = 900)
public class DensityFunctionsNoiseMixin {
    @Shadow
    @Final
    private DensityFunction.NoiseHolder noise;

    @Shadow
    @Final
    private double xzScale;

    @Shadow
    @Final
    private double yScale;

    @Overwrite
    public double compute(DensityFunction.FunctionContext context) {
        Context generation = GenerationFoldContext.wrappedContext();
        if (generation == null) {
            return this.noise.getValue(context.blockX() * this.xzScale, context.blockY() * this.yScale,
                    context.blockZ() * this.xzScale);
        }

        double xzScale = NoiseScaleLadder.installedScale(this.noise, this.xzScale);
        return ContextScaledNoise.sample(generation, this.noise,
                context.blockX(), context.blockY() * this.yScale, context.blockZ(), xzScale, this.xzScale,
                GenerationFoldContext.verticalShare(xzScale, this.yScale));
    }
}
