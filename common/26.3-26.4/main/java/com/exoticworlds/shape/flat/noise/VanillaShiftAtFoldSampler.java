package com.exoticworlds.shape.flat.noise;

import com.exoticworlds.engine.noise.NoiseConstants;
import com.exoticworlds.engine.noise.ShiftKind;
import com.exoticworlds.shape.flat.fold.TranslationLattice;

import net.minecraft.world.level.levelgen.densityfunction.DensityBuffer;
import net.minecraft.world.level.levelgen.densityfunction.DensitySampler;
import net.minecraft.world.level.levelgen.densityfunction.DensityVolume;
import net.minecraft.world.level.levelgen.densityfunction.SamplerContext;
import net.minecraft.world.level.levelgen.synth.Noise;

record VanillaShiftAtFoldSampler(TranslationLattice lattice, Noise noise, double yScale, boolean isTransposed)
        implements DensitySampler {
    @Override
    public void sampleVolume(SamplerContext context, DensityBuffer outputBuffer, DensityVolume volume) {
        DensitySampler.sampleVolumeNaive(context, outputBuffer, volume, this);
    }

    @Override
    public float sampleValue(SamplerContext context, int blockX, int blockY, int blockZ) {
        double x = this.lattice.foldX(blockX, blockZ) * NoiseConstants.SHIFT_SCALE;
        double z = this.lattice.foldZ(blockZ) * NoiseConstants.SHIFT_SCALE;
        float value = this.isTransposed
                ? this.noise.get(z, x, 0.0)
                : this.noise.get(x, blockY * this.yScale, z);
        return value * ShiftKind.AMPLITUDE_BLOCKS;
    }
}
