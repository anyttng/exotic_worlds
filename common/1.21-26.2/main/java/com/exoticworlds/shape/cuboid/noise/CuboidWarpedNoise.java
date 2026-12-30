package com.exoticworlds.shape.cuboid.noise;

import org.jspecify.annotations.Nullable;

import com.exoticworlds.accessors.WrappedNormalNoise;
import com.exoticworlds.core.fold.cuboid.CuboidAtlas;
import com.exoticworlds.engine.noise.BoxDivisors;
import com.exoticworlds.engine.noise.GenerationFoldContext.Context;
import com.exoticworlds.engine.noise.NoiseConstants;
import com.exoticworlds.engine.noise.WarpField;
import com.exoticworlds.engine.noise.WarpSlot;

import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.DensityFunctions;
import net.minecraft.world.level.levelgen.synth.NormalNoise;

record CuboidWarpedNoise(DensityFunction.NoiseHolder noise, @Nullable CuboidWarp warp, double xzScale,
        double vanillaXzScale, double verticalShare) implements WarpField {
    private static final double WARP_DIAGONAL = Math.sqrt(2.0);

    static CuboidWarpedNoise compile(CuboidAtlas atlas, WarpSlot.Request request) {
        return new CuboidWarpedNoise(request.noise(), compileWarp(atlas, request), request.xzScale(),
                request.vanillaXzScale(), request.getVerticalShare());
    }

    private static @Nullable CuboidWarp compileWarp(CuboidAtlas atlas, WarpSlot.Request request) {
        if (request.xzScale() == 0.0
                || !(unwrapped(request.shiftX()) instanceof DensityFunctions.ShiftA alongX)
                || !(unwrapped(request.shiftZ()) instanceof DensityFunctions.ShiftB alongZ)) {
            return null;
        }

        NormalNoise shift = alongX.offsetNoise().noise();
        if (shift == null || shift != alongZ.offsetNoise().noise() || shift.maxValue() <= 0.0) {
            return null;
        }

        double shiftBlocks = NoiseConstants.SHIFT_AMPLITUDE_BLOCKS / request.xzScale();
        return CuboidWarp.of(atlas,
                CuboidOctaves.compile(atlas, NoiseConstants.SHIFT_SCALE, BoxDivisors.UNDIVIDED, shift), shiftBlocks,
                Math.abs(shiftBlocks) * shift.maxValue() * WARP_DIAGONAL);
    }

    private static DensityFunction unwrapped(DensityFunction function) {
        return switch (function) {
            case DensityFunctions.HolderHolder holder -> unwrapped(holder.function().value());
            case DensityFunctions.MarkerOrMarked marked -> unwrapped(marked.wrapped());
            default -> function;
        };
    }

    @Override
    public double sample(Context context, DensityFunction.FunctionContext at, double y) {
        NormalNoise normal = this.noise.noise();
        if (normal == null) {
            return 0.0;
        }

        try (Context.ScaleScope scope = context.withScales(this.xzScale, this.vanillaXzScale, this.verticalShare)) {
            CuboidOctaves octaves =
                    (CuboidOctaves) ((WrappedNormalNoise) (Object) normal).exotic_worlds$getField(context);
            return this.warp == null || !context.getBoxDivisors().isUndivided()
                    ? octaves.sample(at.blockX(), y, at.blockZ())
                    : this.warp.sample(octaves, at.blockX(), y, at.blockZ());
        }
    }
}
