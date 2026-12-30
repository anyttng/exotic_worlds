package com.exoticworlds.shape.cuboid.noise;

import org.jspecify.annotations.Nullable;

import com.exoticworlds.core.feature.NoiseOffset;
import com.exoticworlds.core.fold.cuboid.CuboidFold;
import com.exoticworlds.engine.mechanics.ShapeNoise;
import com.exoticworlds.engine.noise.CompiledOctaves;
import com.exoticworlds.engine.noise.EndIslandField;
import com.exoticworlds.engine.noise.FoldedCompileContext;
import com.exoticworlds.engine.noise.GenerationFoldContext;
import com.exoticworlds.engine.noise.NoiseConstants;
import com.exoticworlds.engine.noise.NoiseFrame;
import com.exoticworlds.engine.noise.NoiseRequest;
import com.exoticworlds.engine.noise.OctaveSampler;
import com.exoticworlds.engine.noise.ShiftKind;
import com.exoticworlds.engine.noise.ShiftSampler;
import com.exoticworlds.engine.noise.SimplexField;
import com.exoticworlds.engine.noise.SlotAxes;
import com.exoticworlds.engine.noise.cuboid.CuboidEndIslands;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Vec3i;
import net.minecraft.world.level.levelgen.densityfunction.CachingDensitySampler;
import net.minecraft.world.level.levelgen.densityfunction.DensityFunction;
import net.minecraft.world.level.levelgen.densityfunction.DensityFunctions;
import net.minecraft.world.level.levelgen.densityfunction.DensitySampler;
import net.minecraft.world.level.levelgen.densityfunction.DistanceMetric;
import net.minecraft.world.level.levelgen.densityfunction.op.SliceFunction;
import net.minecraft.world.level.levelgen.synth.NoiseStack;
import net.minecraft.world.level.levelgen.synth.NormalNoise;
import net.minecraft.world.level.levelgen.synth.SimplexNoise;

public record CuboidNoise(CuboidFold fold) implements ShapeNoise {
    private static final DensityFunction UNSHIFTED = DensityFunctions.zero();

    private static final double WARP_DIAGONAL = Math.sqrt(2.0);

    @Override
    public DensitySampler compileNoise(FoldedCompileContext context, NoiseRequest request) {
        CuboidOctaves octaves = compileOctaves(context.frame(SlotAxes.DEFAULT,
                GenerationFoldContext.verticalShare(request.xzScale(), request.yScale())), request.xzScale(),
                request.stack());
        CuboidWarp warp = compileWarp(context, request);
        if (warp != null) {
            return new CuboidShiftedNoiseSampler(octaves, warp, request.yScale(),
                    request.shiftY().compileSampler(context.vanilla()));
        }

        return request.shiftY().equals(UNSHIFTED)
                ? new OctaveSampler(octaves, request.yScale(), NoiseOffset.NONE)
                : new CuboidRaisedNoiseSampler(octaves, request.yScale(),
                        request.shiftY().compileSampler(context.vanilla()));
    }

    private @Nullable CuboidWarp compileWarp(FoldedCompileContext context, NoiseRequest request) {
        double xzScale = request.vanillaXzScale();
        if (xzScale == 0.0 || request.shiftX().equals(UNSHIFTED) || request.shiftZ().equals(UNSHIFTED)
                || !context.boxDivisors().isUndivided()) {
            return null;
        }

        if (!(shiftSource(request.shiftX().compileSampler(context.vanilla())) instanceof CuboidShiftSampler alongX)
                || !(shiftSource(request.shiftZ().compileSampler(context.vanilla()))
                        instanceof CuboidShiftSampler alongZ)) {
            return null;
        }

        if (alongX.isTransposed() || !alongZ.isTransposed() || !alongX.noise().equals(alongZ.noise())
                || alongX.range() <= 0.0F) {
            return null;
        }

        double shiftBlocks = ShiftKind.AMPLITUDE_BLOCKS / xzScale;
        return CuboidWarp.of(this.fold.getCuboidAtlas(), alongX.octaves(), shiftBlocks,
                Math.abs(shiftBlocks) * alongX.range() * WARP_DIAGONAL);
    }

    private static DensitySampler shiftSource(DensitySampler sampler) {
        return switch (sampler) {
            case CachingDensitySampler cached -> shiftSource(cached.input());
            case SliceFunction.YSampler slice -> shiftSource(slice.input());
            default -> sampler;
        };
    }

    @Override
    public DensitySampler compileStack(FoldedCompileContext context, NoiseStack stack, double xzScale,
            double yScale) {
        NoiseFrame frame = context.frame(SlotAxes.DEFAULT, GenerationFoldContext.UNDECLARED_VERTICAL_SHARE);
        return new OctaveSampler(compileOctaves(frame, xzScale, stack), yScale, NoiseOffset.NONE);
    }

    @Override
    public DensitySampler compileShift(FoldedCompileContext context, Holder<NormalNoise> noise, NoiseStack stack,
            ShiftKind kind) {
        CuboidOctaves octaves = compileOctaves(
                context.frame(SlotAxes.DEFAULT, GenerationFoldContext.UNDECLARED_VERTICAL_SHARE),
                NoiseConstants.SHIFT_SCALE, stack);
        return kind == ShiftKind.SHIFT
                ? new ShiftSampler(octaves, kind.getYScale(), kind.isTransposed())
                : new CuboidShiftSampler(noise, kind.isTransposed(), octaves, stack.range().max());
    }

    @Override
    public DensitySampler createDistanceSampler(Vec3i point, DistanceMetric metric) {
        return new CuboidDistanceSampler(this.fold, new BlockPos(point.getX(), point.getY(), point.getZ()), metric);
    }

    @Override
    public CompiledOctaves compileContextOctaves(double scale, NoiseStack stack) {
        return compileOctaves(NoiseFrame.UNDECLARED, scale, stack);
    }

    private CuboidOctaves compileOctaves(NoiseFrame frame, double scale, NoiseStack stack) {
        if (!frame.isDefault()) {
            throw new IllegalArgumentException("A cuboid samples noise in the default frame only, got " + frame);
        }

        return CuboidOctaves.compile(this.fold.getCuboidAtlas(), scale, frame.boxDivisors(), stack);
    }

    @Override
    public SimplexField createSimplexField(double scale, SimplexNoise noise) {
        return CuboidSimplexStandIn.of(this.fold, this.fold.getCuboidAtlas(), scale, noise);
    }

    @Override
    public EndIslandField createEndIslandField(SimplexNoise islandNoise) {
        CuboidEndIslands islands = CuboidEndIslands.of(this.fold.getCuboidAtlas());
        return (blockX, blockZ) -> islands.outerHeightValue(islandNoise, blockX, blockZ);
    }
}
