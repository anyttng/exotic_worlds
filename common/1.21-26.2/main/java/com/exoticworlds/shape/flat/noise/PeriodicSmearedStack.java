package com.exoticworlds.shape.flat.noise;

import org.jspecify.annotations.Nullable;

import com.exoticworlds.engine.noise.GenerationFoldContext.Context;
import com.exoticworlds.engine.noise.SmearedField;
import com.exoticworlds.shape.flat.fold.PeriodicFold;
import com.exoticworlds.shape.flat.fold.TranslationLattice;

import net.minecraft.world.level.levelgen.synth.ImprovedNoise;
import net.minecraft.world.level.levelgen.synth.PerlinNoise;

@SuppressWarnings("ArrayRecordComponent")
record PeriodicSmearedStack(TranslationLattice blockLattice, @Nullable ImprovedNoise[] leaves,
        @Nullable PeriodicLattice[] lattices, boolean isIndexable, double xzMultiplier, double xzFactor)
        implements SmearedField {
    static PeriodicSmearedStack compile(PeriodicFold fold, Context context, PerlinNoise stack, int octaveCount,
            double xzMultiplier, double xzFactor) {
        @Nullable ImprovedNoise[] leaves = new ImprovedNoise[octaveCount];
        @Nullable PeriodicLattice[] lattices = new PeriodicLattice[octaveCount];
        boolean isIndexable = true;
        double scale = xzMultiplier / xzFactor;
        double pow = 1.0;
        LapFloor floor = LapFloor.of(fold);
        try (Context.ScaleScope scope = context.openScale()) {
            for (int i = 0; i < octaveCount; i++) {
                ImprovedNoise leaf = stack.getOctaveNoise(i);
                if (leaf != null) {
                    scope.rescale(scale * pow);
                    PeriodicLattice lattice = PeriodicNoiseSampler.lattice(leaf.p, leaf.xo, leaf.yo, leaf.zo, fold,
                            context, floor);
                    leaves[i] = leaf;
                    lattices[i] = lattice;
                    isIndexable &= lattice.isIndexable();
                }

                pow /= 2.0;
            }
        }

        return new PeriodicSmearedStack(fold.getBlockLattice(), leaves, lattices, isIndexable, xzMultiplier,
                xzFactor);
    }

    @Override
    public double sample(Context context, int blockX, double y, int blockZ, double yScale) {
        return this.isIndexable
                ? foldedValue(blockX, y, blockZ, yScale)
                : vanillaValue(context, blockX, y, blockZ, yScale);
    }

    private double foldedValue(int blockX, double y, int blockZ, double yScale) {
        double value = 0.0;
        double pow = 1.0;
        for (PeriodicLattice lattice : this.lattices) {
            if (lattice != null) {
                double octaveY = y * pow;
                value += PeriodicNoiseSampler.sample(lattice, blockX, PerlinNoise.wrap(octaveY), blockZ,
                        yScale * pow, octaveY) / pow;
            }

            pow /= 2.0;
        }

        return value;
    }

    @SuppressWarnings("deprecation")
    private double vanillaValue(Context context, int blockX, double y, int blockZ, double yScale) {
        double x = this.blockLattice.foldX(blockX, blockZ) * this.xzMultiplier / this.xzFactor;
        double z = this.blockLattice.foldZ(blockZ) * this.xzMultiplier / this.xzFactor;
        double value = 0.0;
        double pow = 1.0;
        try (Context.BindingScope bindingScope = context.unbound()) {
            for (ImprovedNoise leaf : this.leaves) {
                if (leaf != null) {
                    double octaveY = y * pow;
                    value += leaf.noise(PerlinNoise.wrap(x * pow), PerlinNoise.wrap(octaveY),
                            PerlinNoise.wrap(z * pow), yScale * pow, octaveY) / pow;
                }

                pow /= 2.0;
            }
        }

        return value;
    }
}
