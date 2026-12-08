package com.exoticworlds.mixin;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

import com.exoticworlds.accessors.WrappedBlendedNoise;
import com.exoticworlds.engine.noise.GenerationFoldContext;
import com.exoticworlds.engine.noise.GenerationFoldContext.Context;

import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.synth.BlendedNoise;
import net.minecraft.world.level.levelgen.synth.ImprovedNoise;
import net.minecraft.world.level.levelgen.synth.PerlinNoise;

@Mixin(value = BlendedNoise.class, priority = 900)
public class BlendedNoiseComputeMixin {
    @Unique
    private static final int MAIN_OCTAVES = 8;

    @Unique
    private static final int LIMIT_OCTAVES = 16;

    @Shadow
    @Final
    private PerlinNoise minLimitNoise;

    @Shadow
    @Final
    private PerlinNoise maxLimitNoise;

    @Shadow
    @Final
    private PerlinNoise mainNoise;

    @Shadow
    @Final
    private double xzMultiplier;

    @Shadow
    @Final
    private double yMultiplier;

    @Shadow
    @Final
    private double xzFactor;

    @Shadow
    @Final
    private double yFactor;

    @Shadow
    @Final
    private double smearScaleMultiplier;

    @Overwrite
    @SuppressWarnings("deprecation")
    public double compute(DensityFunction.FunctionContext context) {
        Context generation = GenerationFoldContext.wrappedContext();
        if (generation != null) {
            return ((WrappedBlendedNoise) (Object) this).exotic_worlds$sampleWrapped(generation, context);
        }

        double limitX = context.blockX() * this.xzMultiplier;
        double limitY = context.blockY() * this.yMultiplier;
        double limitZ = context.blockZ() * this.xzMultiplier;
        double mainX = limitX / this.xzFactor;
        double mainY = limitY / this.yFactor;
        double mainZ = limitZ / this.xzFactor;
        double limitSmear = this.yMultiplier * this.smearScaleMultiplier;
        double mainSmear = limitSmear / this.yFactor;
        double blendMin = 0.0;
        double blendMax = 0.0;
        double mainNoiseValue = 0.0;
        double pow = 1.0;
        for (int i = 0; i < MAIN_OCTAVES; i++) {
            ImprovedNoise noise = this.mainNoise.getOctaveNoise(i);
            if (noise != null) {
                mainNoiseValue += noise.noise(PerlinNoise.wrap(mainX * pow), PerlinNoise.wrap(mainY * pow),
                        PerlinNoise.wrap(mainZ * pow), mainSmear * pow, mainY * pow) / pow;
            }

            pow /= 2.0;
        }

        double factor = (mainNoiseValue / 10.0 + 1.0) / 2.0;
        boolean isMax = factor >= 1.0;
        boolean isMin = factor <= 0.0;
        pow = 1.0;
        for (int i = 0; i < LIMIT_OCTAVES; i++) {
            double wx = PerlinNoise.wrap(limitX * pow);
            double wy = PerlinNoise.wrap(limitY * pow);
            double wz = PerlinNoise.wrap(limitZ * pow);
            double yScalePow = limitSmear * pow;
            ImprovedNoise minNoise = isMax ? null : this.minLimitNoise.getOctaveNoise(i);
            if (minNoise != null) {
                blendMin += minNoise.noise(wx, wy, wz, yScalePow, limitY * pow) / pow;
            }

            ImprovedNoise maxNoise = isMin ? null : this.maxLimitNoise.getOctaveNoise(i);
            if (maxNoise != null) {
                blendMax += maxNoise.noise(wx, wy, wz, yScalePow, limitY * pow) / pow;
            }

            pow /= 2.0;
        }

        return exotic_worlds$blendLimits(factor, blendMin / 512.0, blendMax / 512.0) / 128.0;
    }

    @Unique
    private static double exotic_worlds$blendLimits(double factor, double min, double max) {
        if (factor < 0.0) {
            return min;
        }

        return factor > 1.0 ? max : min + factor * (max - min);
    }
}
