package com.exoticworlds.shape.flat.noise;

import com.exoticworlds.engine.noise.CompiledOctaves;
import com.exoticworlds.shape.flat.fold.TranslationLattice;

import net.minecraft.world.level.levelgen.synth.Noise;

record VanillaAtFoldOctaves(TranslationLattice lattice, Noise noise, double scale) implements CompiledOctaves {
    private static final double NO_SHIFT = 0.0;

    @Override
    public float sample(double x, double y, double z) {
        return VanillaAtFoldSampler.valueAt(this.lattice, this.noise, this.scale, x, y, z, NO_SHIFT, NO_SHIFT);
    }
}
