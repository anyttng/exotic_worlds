package com.exoticworlds.compat.c2me;

import com.exoticworlds.accessors.ScaledShiftedNoise;
import com.exoticworlds.compat.worldgen.ShiftedNoiseFold;
import com.exoticworlds.engine.noise.GenerationFoldContext;

import java.util.Objects;

import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.world.level.levelgen.DensityFunction;

record ScaledShiftedStandIn(DensityFunction.NoiseHolder noise, DensityFunction shiftX, DensityFunction shiftZ,
        double scale, boolean isShiftScaled, double multiplier, double offset)
        implements DensityFunction, ScaledShiftedNoise {
    @Override
    public DensityFunction.NoiseHolder exotic_worlds$getNoise() {
        return this.noise;
    }

    @Override
    public double exotic_worlds$getScale() {
        return this.scale;
    }

    @Override
    public boolean exotic_worlds$isShiftScaled() {
        return this.isShiftScaled;
    }

    @Override
    public double compute(DensityFunction.FunctionContext context) {
        GenerationFoldContext.Context generation = Objects.requireNonNull(GenerationFoldContext.wrappedContext());
        ShiftedNoiseFold fold = ShiftedNoiseFold.of(this);
        return fold.sample(generation, context.blockX(), context.blockZ(), this.shiftX.compute(context),
                this.shiftZ.compute(context), fold.warpDivisor(generation.getFold())) * this.multiplier
                + this.offset;
    }

    @Override
    public void fillArray(double[] densities, DensityFunction.ContextProvider contextProvider) {
        contextProvider.fillAllDirectly(densities, this);
    }

    @Override
    public DensityFunction mapAll(DensityFunction.Visitor visitor) {
        return visitor.apply(new ScaledShiftedStandIn(visitor.visitNoise(this.noise), this.shiftX.mapAll(visitor),
                this.shiftZ.mapAll(visitor), this.scale, this.isShiftScaled, this.multiplier, this.offset));
    }

    @Override
    public double minValue() {
        return -this.maxValue();
    }

    @Override
    public double maxValue() {
        return this.noise.maxValue();
    }

    @Override
    public KeyDispatchDataCodec<? extends DensityFunction> codec() {
        throw new UnsupportedOperationException();
    }
}
