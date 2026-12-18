package com.exoticworlds.engine.noise.cuboid;

import org.jspecify.annotations.Nullable;

import com.exoticworlds.accessors.CuboidOctavesHolder;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.fold.cuboid.CuboidAtlas;
import com.exoticworlds.engine.noise.GenerationFoldContext.Context;
import com.exoticworlds.engine.noise.NoiseConstants;

import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.DensityFunctions;
import net.minecraft.world.level.levelgen.synth.NormalNoise;

public final class CuboidWarpSlot {
    private static final double WARP_DIAGONAL = Math.sqrt(2.0);

    private record Held(WorldFold fold, double xzScale, @Nullable CuboidWarp warp) {
    }

    private volatile @Nullable Held held;

    public @Nullable CuboidWarp getWarp(Context context, CuboidAtlas atlas, DensityFunction shiftX,
            DensityFunction shiftZ, double xzScale) {
        if (!context.getBoxDivisors().isUndivided()) {
            return null;
        }

        WorldFold fold = context.getFold();
        Held current = this.held;
        if (current != null && current.fold() == fold && current.xzScale() == xzScale) {
            return current.warp();
        }

        CuboidWarp built = compile(context, atlas, shiftX, shiftZ, xzScale);
        this.held = new Held(fold, xzScale, built);
        return built;
    }

    private static @Nullable CuboidWarp compile(Context context, CuboidAtlas atlas, DensityFunction shiftX,
            DensityFunction shiftZ, double xzScale) {
        if (xzScale == 0.0
                || !(unwrapped(shiftX) instanceof DensityFunctions.ShiftA alongX)
                || !(unwrapped(shiftZ) instanceof DensityFunctions.ShiftB alongZ)) {
            return null;
        }

        NormalNoise shift = alongX.offsetNoise().noise();
        if (shift == null || shift != alongZ.offsetNoise().noise() || shift.maxValue() <= 0.0) {
            return null;
        }

        try (Context.ScaleScope scope = context.withScale(NoiseConstants.SHIFT_SCALE)) {
            double shiftBlocks = NoiseConstants.SHIFT_AMPLITUDE_BLOCKS / xzScale;
            return CuboidWarp.of(atlas, ((CuboidOctavesHolder) (Object) shift).exotic_worlds$cuboidOctaves(context,
                    atlas), shiftBlocks, Math.abs(shiftBlocks) * shift.maxValue() * WARP_DIAGONAL);
        }
    }

    private static DensityFunction unwrapped(DensityFunction function) {
        return switch (function) {
            case DensityFunctions.HolderHolder holder -> unwrapped(holder.function().value());
            case DensityFunctions.MarkerOrMarked marked -> unwrapped(marked.wrapped());
            default -> function;
        };
    }
}
