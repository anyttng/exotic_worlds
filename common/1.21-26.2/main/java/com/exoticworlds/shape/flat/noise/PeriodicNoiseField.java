package com.exoticworlds.shape.flat.noise;

import com.exoticworlds.accessors.NoiseOriginHolder;
import com.exoticworlds.core.feature.noise.NoiseOffset;
import com.exoticworlds.engine.noise.GenerationFoldContext.Context;
import com.exoticworlds.engine.noise.NoiseConstants;
import com.exoticworlds.engine.noise.NoiseField;
import com.exoticworlds.engine.noise.SlotAxes;
import com.exoticworlds.engine.noise.SlotAxis;
import com.exoticworlds.shape.flat.fold.PeriodicFold;
import com.exoticworlds.shape.flat.fold.TranslationLattice;

import net.minecraft.world.level.levelgen.synth.NormalNoise;

record PeriodicNoiseField(TranslationLattice lattice, NormalNoise noise, PeriodicOctaveSampler first,
        PeriodicOctaveSampler second, boolean isIndexable, boolean isYCarryingWorldAxis, double valueFactor,
        NoiseOffset offset) implements NoiseField {
    private static final double UNSMEARED = 0.0;

    static PeriodicNoiseField compile(PeriodicFold fold, Context context, NormalNoise noise) {
        PeriodicOctaveSampler first = PeriodicOctaveSampler.compile(fold, context, noise.first);
        PeriodicOctaveSampler second;
        try (Context.ScaleScope scope = context.openScale()) {
            scope.rescale(context.getHorizontalScale() * NoiseConstants.SECOND_LAYER_DETUNE);
            second = PeriodicOctaveSampler.compile(fold, context, noise.second);
        }

        NoiseOffset offset = ((NoiseOriginHolder) (Object) noise).exotic_worlds$getNoiseOrigin()
                .offsetAt(fold, context.getHorizontalScale(), context.getVerticalShare());
        return new PeriodicNoiseField(fold.getBlockLattice(), noise, first, second,
                first.isIndexable() && second.isIndexable(), context.getSlotAxes().y().hasWorldAxis(),
                noise.valueFactor, offset);
    }

    @Override
    public double sample(Context context, double x, double y, double z) {
        return (this.isIndexable ? foldedValue(x, y, z) : vanillaAtFoldedSlots(context, x, y, z)) + this.offset.get();
    }

    @Override
    public double sampleWarped(Context context, int blockX, double y, int blockZ, double shiftX, double shiftZ,
            double warpDivisor) {
        double vanillaScale = context.getVanillaScale();
        double value = this.isIndexable
                && DomainWarp.canCarry(this.lattice, blockX, blockZ, shiftX, shiftZ, vanillaScale)
                        ? foldedValue(DomainWarp.applyX(this.lattice, blockX, blockZ, shiftX, warpDivisor), y,
                                DomainWarp.applyZ(this.lattice, blockZ, shiftZ, warpDivisor))
                        : vanillaValue(context, this.lattice.foldX(blockX, blockZ) * vanillaScale + shiftX, y,
                                this.lattice.foldZ(blockZ) * vanillaScale + shiftZ);
        return value + this.offset.get();
    }

    private double foldedValue(double x, double y, double z) {
        double detunedY = this.isYCarryingWorldAxis ? y : y * NoiseConstants.SECOND_LAYER_DETUNE;
        return (this.first.sample(x, y, z, UNSMEARED, UNSMEARED, false)
                + this.second.sample(x, detunedY, z, UNSMEARED, UNSMEARED, false)) * this.valueFactor;
    }

    private double vanillaAtFoldedSlots(Context context, double x, double y, double z) {
        SlotAxes axes = context.getSlotAxes();
        double worldZ = worldCoord(axes, SlotAxis.Z, x, y, z);
        double foldedX = this.lattice.foldX(worldCoord(axes, SlotAxis.X, x, y, z), worldZ);
        double foldedZ = this.lattice.foldZ(worldZ);
        return vanillaValue(context, vanillaSlot(context, axes.x(), x, foldedX, foldedZ),
                vanillaSlot(context, axes.y(), y, foldedX, foldedZ),
                vanillaSlot(context, axes.z(), z, foldedX, foldedZ));
    }

    private double vanillaValue(Context context, double x, double y, double z) {
        try (Context.BindingScope bindingScope = context.unbound()) {
            return this.noise.getValue(x, y, z);
        }
    }

    private static double worldCoord(SlotAxes axes, SlotAxis axis, double x, double y, double z) {
        if (axes.x() == axis) {
            return x;
        }

        if (axes.y() == axis) {
            return y;
        }

        return axes.z() == axis ? z : 0.0;
    }

    private static double vanillaSlot(Context context, SlotAxis axis, double raw, double foldedX, double foldedZ) {
        return switch (axis) {
            case X -> foldedX * context.getVanillaScale() / AxisDivisors.of(context.getDivisors()).x();
            case Z -> foldedZ * context.getVanillaScale() / AxisDivisors.of(context.getDivisors()).z();
            case NONE -> raw;
        };
    }
}
