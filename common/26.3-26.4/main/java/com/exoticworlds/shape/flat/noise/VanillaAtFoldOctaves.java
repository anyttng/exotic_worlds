package com.exoticworlds.shape.flat.noise;

import com.exoticworlds.core.fold.TranslationLattice;
import com.exoticworlds.engine.noise.CompiledOctaves;
import com.exoticworlds.engine.noise.FoldedSamplers;

import net.minecraft.world.level.levelgen.synth.Noise;

record VanillaAtFoldOctaves(TranslationLattice lattice, Noise noise, double scale) implements CompiledOctaves {
    private static final double NO_SHIFT = 0.0;

    @Override
    public float sample(double x, double y, double z) {
        return FoldedSamplers.vanillaAtFold(this.lattice, this.noise, this.scale, x, y, z, NO_SHIFT, NO_SHIFT);
    }

    @Override
    public boolean isIndexable() {
        return true;
    }
}
