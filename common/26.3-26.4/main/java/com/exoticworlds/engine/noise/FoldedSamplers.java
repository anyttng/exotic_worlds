package com.exoticworlds.engine.noise;

import com.exoticworlds.engine.mechanics.ShapeMechanics;
import com.exoticworlds.engine.mechanics.ShapeNoise;

import net.minecraft.core.Holder;
import net.minecraft.core.Vec3i;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.densityfunction.DensityBuffer;
import net.minecraft.world.level.levelgen.densityfunction.DensityFunction;
import net.minecraft.world.level.levelgen.densityfunction.DensitySampler;
import net.minecraft.world.level.levelgen.densityfunction.DensityVolume;
import net.minecraft.world.level.levelgen.densityfunction.DistanceMetric;
import net.minecraft.world.level.levelgen.densityfunction.SamplerContext;
import net.minecraft.world.level.levelgen.densityfunction.op.BinaryFunction;
import net.minecraft.world.level.levelgen.densityfunction.op.ClampFunction;
import net.minecraft.world.level.levelgen.densityfunction.op.LerpFunction;
import net.minecraft.world.level.levelgen.synth.BlendedNoise;
import net.minecraft.world.level.levelgen.synth.Noise;
import net.minecraft.world.level.levelgen.synth.NoiseStack;
import net.minecraft.world.level.levelgen.synth.NormalNoise;
import net.minecraft.world.level.levelgen.synth.SimplexNoise;

public final class FoldedSamplers {
    private static final float BLEND_CHOICE_OFFSET = 0.5F;

    private static final float BLEND_CHOICE_MIN = 0.0F;

    private static final float BLEND_CHOICE_MAX = 1.0F;

    private static final int END_ISLAND_RANDOM_SKIP = 17292;

    public static NoiseStack stack(FoldedCompileContext context, Holder<NormalNoise> noise) {
        return getStack(context.vanilla().createNoiseSampler(noise));
    }

    public static DensitySampler compileNoise(FoldedCompileContext context, Holder<NormalNoise> noise,
            double vanillaXzScale, double yScale, DensityFunction shiftX, DensityFunction shiftY,
            DensityFunction shiftZ) {
        return getShapeNoise(context).compileNoise(context, new NoiseRequest(noise, stack(context, noise),
                context.ladder().getSeparated(noise, vanillaXzScale), vanillaXzScale, yScale, shiftX, shiftY, shiftZ));
    }

    public static DensitySampler shift(FoldedCompileContext context, Holder<NormalNoise> noise) {
        return compileShift(context, noise, ShiftKind.SHIFT);
    }

    public static DensitySampler shiftA(FoldedCompileContext context, Holder<NormalNoise> noise) {
        return compileShift(context, noise, ShiftKind.SHIFT_A);
    }

    public static DensitySampler shiftB(FoldedCompileContext context, Holder<NormalNoise> noise) {
        return compileShift(context, noise, ShiftKind.SHIFT_B);
    }

    private static DensitySampler compileShift(FoldedCompileContext context, Holder<NormalNoise> noise,
            ShiftKind kind) {
        return getShapeNoise(context).compileShift(context, noise, stack(context, noise), kind);
    }

    public static DensitySampler blended(FoldedCompileContext context, BlendedNoise blended) {
        BlendedNoise.FbmSet fbms = blended.createFbmSet(context.vanilla().createRandom(BlendedNoise.NOISE_SEED));
        double xzMultiplier = blended.xzMultiplier();
        double yMultiplier = blended.yMultiplier();
        ShapeNoise shapeNoise = getShapeNoise(context);
        DensitySampler minLimit = shapeNoise.compileStack(context, fbms.minLimitNoise(), xzMultiplier, yMultiplier);
        DensitySampler maxLimit = shapeNoise.compileStack(context, fbms.maxLimitNoise(), xzMultiplier, yMultiplier);
        DensitySampler main = shapeNoise.compileStack(context, fbms.mainNoise(), xzMultiplier / blended.xzFactor(),
                yMultiplier / blended.yFactor());
        DensitySampler choice = new ClampFunction.Sampler(
                new BinaryFunction.ConstAddSampler(main, BLEND_CHOICE_OFFSET), BLEND_CHOICE_MIN, BLEND_CHOICE_MAX);
        return new LerpFunction.Sampler(choice, minLimit, maxLimit);
    }

    @SuppressWarnings("deprecation")
    public static DensitySampler endIslands(FoldedCompileContext context) {
        RandomSource islandRandom = context.vanilla().createEndIslandRandom();
        islandRandom.consumeCount(END_ISLAND_RANDOM_SKIP);
        SimplexNoise islandNoise = new SimplexNoise(islandRandom, true);
        return new EndIslandSampler(getShapeNoise(context).createEndIslandField(islandNoise));
    }

    public static DensitySampler distanceToPoint(FoldedCompileContext context, Vec3i point, DistanceMetric metric) {
        return getShapeNoise(context).createDistanceSampler(point, metric);
    }

    private static ShapeNoise getShapeNoise(FoldedCompileContext context) {
        return ShapeMechanics.of(context.fold()).getNoise();
    }

    static NoiseStack getStack(Noise noise) {
        if (!(noise instanceof NoiseStack stack)) {
            throw new IllegalArgumentException("A folded noise samples a NoiseStack, got " + noise.getClass().getName());
        }

        return stack;
    }

    private record EndIslandSampler(EndIslandField islands) implements DensitySampler {
        @Override
        public void sampleVolume(SamplerContext context, DensityBuffer outputBuffer, DensityVolume volume) {
            for (int z = 0; z < volume.sizeZ(); z++) {
                int blockZ = volume.blockZ(z);
                for (int x = 0; x < volume.sizeX(); x++) {
                    float value = this.sampleValue(context, volume.blockX(x), 0, blockZ);
                    outputBuffer.setRange(volume.indexUnchecked(x, 0, z), volume.sizeY(), value);
                }
            }
        }

        @Override
        public float sampleValue(SamplerContext context, int blockX, int blockY, int blockZ) {
            return (float) EndIslandHeights.density(this.islands.outerHeightValue(blockX, blockZ));
        }
    }

    private FoldedSamplers() {
    }
}
