package com.exoticworlds.engine.noise;

import org.jspecify.annotations.Nullable;

import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.engine.mechanics.ShapeMechanics;

import net.minecraft.world.level.levelgen.DensityFunction;

public final class WarpSlot {
    public record Request(DensityFunction.NoiseHolder noise, DensityFunction shiftX, DensityFunction shiftZ,
            double xzScale, double vanillaXzScale, double yScale) {
        public double getVerticalShare() {
            return GenerationFoldContext.verticalShare(this.xzScale, this.yScale);
        }
    }

    private record Held(WorldFold fold, double xzScale, WarpField field) {
    }

    private volatile @Nullable Held held;

    public @Nullable WarpField find(WorldFold fold, double xzScale) {
        Held current = this.held;
        return current != null && current.fold() == fold && current.xzScale() == xzScale ? current.field() : null;
    }

    public WarpField compile(WorldFold fold, Request request) {
        WarpField built = ShapeMechanics.of(fold).getNoise().compileWarp(request);
        this.held = new Held(fold, request.xzScale(), built);
        return built;
    }
}
