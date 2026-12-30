package com.exoticworlds.shape.flat.noise;

import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.engine.noise.ContextScaledNoise;
import com.exoticworlds.engine.noise.GenerationFoldContext.Context;
import com.exoticworlds.engine.noise.NoiseFeatures;
import com.exoticworlds.engine.noise.WarpField;
import com.exoticworlds.engine.noise.WarpSlot;

import net.minecraft.world.level.levelgen.DensityFunction;

record PeriodicWarp(DensityFunction.NoiseHolder noise, DensityFunction shiftX, DensityFunction shiftZ, double xzScale,
        double vanillaXzScale, double verticalShare, double warpDivisor) implements WarpField {
    static PeriodicWarp compile(WorldFold fold, WarpSlot.Request request) {
        double verticalShare = request.getVerticalShare();
        return new PeriodicWarp(request.noise(), request.shiftX(), request.shiftZ(), request.xzScale(),
                request.vanillaXzScale(), verticalShare,
                NoiseFeatures.getOrigin(request.noise()).warpDivisorAt(fold, request.xzScale(), verticalShare));
    }

    @Override
    public double sample(Context context, DensityFunction.FunctionContext at, double y) {
        if (this.xzScale == 0.0) {
            return ContextScaledNoise.sample(context, this.noise, at.blockX(), y, at.blockZ(), this.xzScale,
                    this.vanillaXzScale, this.verticalShare);
        }

        return ContextScaledNoise.sampleWarped(context, this.noise, at.blockX(), y, at.blockZ(),
                this.shiftX.compute(at), this.shiftZ.compute(at), this.warpDivisor, this.xzScale,
                this.vanillaXzScale, this.verticalShare);
    }
}
