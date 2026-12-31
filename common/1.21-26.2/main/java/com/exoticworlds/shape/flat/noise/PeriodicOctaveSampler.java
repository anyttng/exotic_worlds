package com.exoticworlds.shape.flat.noise;

import org.jspecify.annotations.Nullable;

import com.exoticworlds.accessors.NoiseHalfHolder;
import com.exoticworlds.engine.noise.GenerationFoldContext.Context;
import com.exoticworlds.engine.noise.OctaveField;
import com.exoticworlds.shape.flat.fold.PeriodicFold;

import it.unimi.dsi.fastutil.doubles.DoubleList;
import net.minecraft.world.level.levelgen.synth.ImprovedNoise;
import net.minecraft.world.level.levelgen.synth.PerlinNoise;

final class PeriodicOctaveSampler implements OctaveField {
    private final @Nullable PeriodicLattice[] lattices;

    private final double[] amplitudes;

    private final double lowestFreqInputFactor;

    private final double lowestFreqValueFactor;

    private final boolean isYCarryingWorldAxis;

    private PeriodicOctaveSampler(@Nullable PeriodicLattice[] lattices, double[] amplitudes,
            double lowestFreqInputFactor, double lowestFreqValueFactor, boolean isYCarryingWorldAxis) {
        this.lattices = lattices;
        this.amplitudes = amplitudes;
        this.lowestFreqInputFactor = lowestFreqInputFactor;
        this.lowestFreqValueFactor = lowestFreqValueFactor;
        this.isYCarryingWorldAxis = isYCarryingWorldAxis;
    }

    static PeriodicOctaveSampler compile(PeriodicFold fold, Context context, PerlinNoise noise) {
        double baseScale = context.getHorizontalScale();
        DoubleList octaveFactors = ((NoiseHalfHolder) (Object) noise).exotic_worlds$octaveFactorsAt(fold, baseScale,
                context.getVerticalShare());
        int octaves = noise.amplitudes.size();
        @Nullable PeriodicLattice[] lattices = new PeriodicLattice[octaves];
        double factor = noise.lowestFreqInputFactor;
        LapFloor floor = LapFloor.of(fold);
        try (Context.ScaleScope scope = context.openScale()) {
            for (int i = 0; i < octaves; i++) {
                ImprovedNoise leaf = noise.getOctaveNoise(octaves - 1 - i);
                if (leaf != null) {
                    scope.rescale(baseScale * octaveFactors.getDouble(i) * factor);
                    lattices[i] = PeriodicNoiseSampler.lattice(leaf.p, leaf.xo, leaf.yo, leaf.zo, fold, context,
                            floor);
                }

                factor *= 2.0;
            }
        }

        return new PeriodicOctaveSampler(lattices, noise.amplitudes.toDoubleArray(), noise.lowestFreqInputFactor,
                noise.lowestFreqValueFactor, context.getSlotAxes().y().hasWorldAxis());
    }

    boolean isIndexable() {
        for (PeriodicLattice lattice : this.lattices) {
            if (lattice != null && !lattice.isIndexable()) {
                return false;
            }
        }

        return true;
    }

    @Override
    public double sample(double x, double y, double z, double yScale, double yFudge, boolean shouldUseNoiseOrigin) {
        double value = 0.0;
        double factor = this.lowestFreqInputFactor;
        double valueFactor = this.lowestFreqValueFactor;
        for (int i = 0; i < this.lattices.length; i++) {
            PeriodicLattice lattice = this.lattices[i];
            if (lattice != null) {
                double octaveY = shouldUseNoiseOrigin
                        ? -lattice.yOffset()
                        : this.isYCarryingWorldAxis ? y : PerlinNoise.wrap(y * factor);
                value += this.amplitudes[i] * PeriodicNoiseSampler.sample(lattice, x, octaveY, z, yScale * factor,
                        yFudge * factor) * valueFactor;
            }

            factor *= 2.0;
            valueFactor /= 2.0;
        }

        return value;
    }
}
