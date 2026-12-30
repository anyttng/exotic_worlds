package com.exoticworlds.shape.flat.noise;

import com.exoticworlds.core.feature.NoiseOffset;
import com.exoticworlds.core.fold.TranslationLattice;
import com.exoticworlds.engine.noise.CompiledOctaves;
import com.exoticworlds.engine.noise.DomainWarp;

import net.minecraft.world.level.levelgen.densityfunction.DensityBuffer;
import net.minecraft.world.level.levelgen.densityfunction.DensitySampler;
import net.minecraft.world.level.levelgen.densityfunction.DensityVolume;
import net.minecraft.world.level.levelgen.densityfunction.SamplerContext;
import net.minecraft.world.level.levelgen.synth.Noise;

record ShiftedNoiseSampler(TranslationLattice lattice, CompiledOctaves octaves, Noise noise, double xzScale,
        double vanillaXzScale, double yScale, NoiseOffset offset, double warpDivisor, DensitySampler shiftX,
        DensitySampler shiftY, DensitySampler shiftZ) implements DensitySampler {
    @Override
    public void sampleVolume(SamplerContext context, DensityBuffer outputBuffer, DensityVolume volume) {
        DensitySampler.sampleVolumeNaive(context, outputBuffer, volume, this);
    }

    @Override
    public float sampleValue(SamplerContext context, int blockX, int blockY, int blockZ) {
        double x = blockX;
        double y = blockY * this.yScale + this.shiftY.sampleValue(context, blockX, blockY, blockZ);
        double z = blockZ;
        if (this.xzScale != 0.0) {
            double shiftX = this.shiftX.sampleValue(context, blockX, blockY, blockZ);
            double shiftZ = this.shiftZ.sampleValue(context, blockX, blockY, blockZ);
            if (!DomainWarp.canCarry(this.lattice, blockX, blockZ, shiftX, shiftZ, this.vanillaXzScale)) {
                return VanillaAtFoldSampler.valueAt(this.lattice, this.noise, this.vanillaXzScale, blockX, y, blockZ,
                        shiftX, shiftZ) + (float) this.offset.get();
            }

            x = DomainWarp.applyX(this.lattice, blockX, blockZ, shiftX, this.warpDivisor);
            z = DomainWarp.applyZ(this.lattice, blockZ, shiftZ, this.warpDivisor);
        }

        return this.octaves.sample(x, y, z) + (float) this.offset.get();
    }
}
