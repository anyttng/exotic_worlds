package com.exoticworlds.shape.flat.noise;

import com.exoticworlds.core.feature.noise.NoiseOffset;
import com.exoticworlds.shape.flat.fold.TranslationLattice;

import net.minecraft.world.level.levelgen.densityfunction.DensityBuffer;
import net.minecraft.world.level.levelgen.densityfunction.DensitySampler;
import net.minecraft.world.level.levelgen.densityfunction.DensityVolume;
import net.minecraft.world.level.levelgen.densityfunction.SamplerContext;
import net.minecraft.world.level.levelgen.synth.Noise;

record VanillaAtFoldSampler(TranslationLattice lattice, Noise noise, double xzScale, double yScale,
        NoiseOffset offset, DensitySampler shiftX, DensitySampler shiftY, DensitySampler shiftZ)
        implements DensitySampler {
    @Override
    public void sampleVolume(SamplerContext context, DensityBuffer outputBuffer, DensityVolume volume) {
        DensitySampler.sampleVolumeNaive(context, outputBuffer, volume, this);
    }

    @Override
    public float sampleValue(SamplerContext context, int blockX, int blockY, int blockZ) {
        double y = blockY * this.yScale + this.shiftY.sampleValue(context, blockX, blockY, blockZ);
        return valueAt(this.lattice, this.noise, this.xzScale, blockX, y, blockZ,
                this.shiftX.sampleValue(context, blockX, blockY, blockZ),
                this.shiftZ.sampleValue(context, blockX, blockY, blockZ))
                + (float) this.offset.get();
    }

    static float valueAt(TranslationLattice lattice, Noise noise, double xzScale, double x, double y, double z,
            double shiftX, double shiftZ) {
        return noise.get(lattice.foldX(x, z) * xzScale + shiftX, y, lattice.foldZ(z) * xzScale + shiftZ);
    }
}
