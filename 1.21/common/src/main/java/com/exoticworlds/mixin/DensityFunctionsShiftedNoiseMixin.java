package com.exoticworlds.mixin;

import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.engine.noise.ContextScaledNoise;
import com.exoticworlds.engine.noise.DomainWarp.Divisor;
import com.exoticworlds.engine.noise.GenerationFoldContext;
import com.exoticworlds.engine.noise.GenerationFoldContext.Context;
import com.exoticworlds.engine.noise.NoiseFeatures;
import com.exoticworlds.engine.noise.NoiseScaleLadder;

import net.minecraft.world.level.levelgen.DensityFunction;

@Mixin(targets = "net.minecraft.world.level.levelgen.DensityFunctions$ShiftedNoise", priority = 900)
public class DensityFunctionsShiftedNoiseMixin {
    @Unique
    private @Nullable Divisor exotic_worlds$warpDivisor;

    @Shadow
    @Final
    private DensityFunction shiftX;

    @Shadow
    @Final
    private DensityFunction shiftY;

    @Shadow
    @Final
    private DensityFunction shiftZ;

    @Shadow
    @Final
    private double xzScale;

    @Shadow
    @Final
    private double yScale;

    @Shadow
    @Final
    private DensityFunction.NoiseHolder noise;

    @Overwrite
    public double compute(DensityFunction.FunctionContext context) {
        Context generation = GenerationFoldContext.wrappedContext();
        if (generation == null) {
            double x = context.blockX() * this.xzScale + this.shiftX.compute(context);
            double y = context.blockY() * this.yScale + this.shiftY.compute(context);
            double z = context.blockZ() * this.xzScale + this.shiftZ.compute(context);
            return this.noise.getValue(x, y, z);
        }

        WorldFold fold = generation.getFold();
        double xzScale = NoiseScaleLadder.installedScale(this.noise, this.xzScale);
        double verticalShare = GenerationFoldContext.verticalShare(xzScale, this.yScale);
        double y = context.blockY() * this.yScale + this.shiftY.compute(context);
        if (xzScale == 0.0) {
            return ContextScaledNoise.sample(generation, this.noise, context.blockX(), y, context.blockZ(), xzScale,
                    this.xzScale, verticalShare);
        }

        return ContextScaledNoise.sampleWarped(generation, this.noise, context.blockX(), y, context.blockZ(),
                this.shiftX.compute(context), this.shiftZ.compute(context),
                this.exotic_worlds$warpDivisor(fold, xzScale), xzScale, this.xzScale, verticalShare);
    }

    @Unique
    private double exotic_worlds$warpDivisor(WorldFold fold, double xzScale) {
        Divisor divisor = this.exotic_worlds$warpDivisor;
        if (divisor == null || divisor.fold() != fold) {
            divisor = new Divisor(fold, NoiseFeatures.getOrigin(this.noise).warpDivisorAt(fold, xzScale,
                    GenerationFoldContext.verticalShare(xzScale, this.yScale)));
            this.exotic_worlds$warpDivisor = divisor;
        }

        return divisor.value();
    }
}
