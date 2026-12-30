package com.exoticworlds.mixin;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

import com.exoticworlds.accessors.WrappedBlendedNoise;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.engine.mechanics.ShapeMechanics;
import com.exoticworlds.engine.mechanics.ShapeNoise;
import com.exoticworlds.engine.noise.ContextKeyedCache;
import com.exoticworlds.engine.noise.GenerationFoldContext.Context;
import com.exoticworlds.engine.noise.SmearedField;

import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.synth.BlendedNoise;
import net.minecraft.world.level.levelgen.synth.PerlinNoise;

@Mixin(BlendedNoise.class)
public class BlendedNoiseMixin implements WrappedBlendedNoise {
    @Unique
    private static final int MAIN_OCTAVES = 8;

    @Unique
    private static final int LIMIT_OCTAVES = 16;

    @Unique
    private static final double UNFACTORED = 1.0;

    @Unique
    private final ContextKeyedCache<SmearedField[]> exotic_worlds$stacks = new ContextKeyedCache<>();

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

    @Override
    public double exotic_worlds$sampleWrapped(Context generation, DensityFunction.FunctionContext context) {
        int blockX = context.blockX();
        int blockZ = context.blockZ();
        double limitY = context.blockY() * this.yMultiplier;
        double limitSmear = this.yMultiplier * this.smearScaleMultiplier;
        SmearedField[] stacks = exotic_worlds$getStacks(generation);
        double mainNoiseValue = stacks[0].sample(generation, blockX, limitY / this.yFactor, blockZ,
                limitSmear / this.yFactor);
        double factor = (mainNoiseValue / 10.0 + 1.0) / 2.0;
        double blendMin = factor >= 1.0 ? 0.0 : stacks[1].sample(generation, blockX, limitY, blockZ, limitSmear);
        double blendMax = factor <= 0.0 ? 0.0 : stacks[2].sample(generation, blockX, limitY, blockZ, limitSmear);
        return exotic_worlds$blendLimits(factor, blendMin / 512.0, blendMax / 512.0) / 128.0;
    }

    @Unique
    private SmearedField[] exotic_worlds$getStacks(Context generation) {
        WorldFold fold = generation.getFold();
        SmearedField[] cached = this.exotic_worlds$stacks.find(fold, generation);
        if (cached != null) {
            return cached;
        }

        ShapeNoise shapeNoise = ShapeMechanics.of(fold).getNoise();
        return this.exotic_worlds$stacks.put(fold, generation, new SmearedField[] {
                shapeNoise.compileSmearedStack(generation, this.mainNoise, MAIN_OCTAVES, this.xzMultiplier,
                        this.xzFactor),
                shapeNoise.compileSmearedStack(generation, this.minLimitNoise, LIMIT_OCTAVES, this.xzMultiplier,
                        UNFACTORED),
                shapeNoise.compileSmearedStack(generation, this.maxLimitNoise, LIMIT_OCTAVES, this.xzMultiplier,
                        UNFACTORED)});
    }

    @Unique
    private static double exotic_worlds$blendLimits(double factor, double min, double max) {
        if (factor < 0.0) {
            return min;
        }

        return factor > 1.0 ? max : min + factor * (max - min);
    }
}
