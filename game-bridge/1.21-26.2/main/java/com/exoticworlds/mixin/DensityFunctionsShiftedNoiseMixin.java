package com.exoticworlds.mixin;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.engine.noise.GenerationFoldContext;
import com.exoticworlds.engine.noise.GenerationFoldContext.Context;
import com.exoticworlds.engine.noise.NoiseScaleLadder;
import com.exoticworlds.engine.noise.WarpField;
import com.exoticworlds.engine.noise.WarpSlot;

import net.minecraft.world.level.levelgen.DensityFunction;

@Mixin(targets = "net.minecraft.world.level.levelgen.DensityFunctions$ShiftedNoise", priority = 900)
public class DensityFunctionsShiftedNoiseMixin {
    @Unique
    private final WarpSlot exotic_worlds$warpSlot = new WarpSlot();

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
        double y = context.blockY() * this.yScale + this.shiftY.compute(context);
        WarpField field = this.exotic_worlds$warpSlot.find(fold, xzScale);
        if (field == null) {
            field = this.exotic_worlds$warpSlot.compile(fold, new WarpSlot.Request(this.noise, this.shiftX,
                    this.shiftZ, xzScale, this.xzScale, this.yScale));
        }

        return field.sample(generation, context, y);
    }
}
