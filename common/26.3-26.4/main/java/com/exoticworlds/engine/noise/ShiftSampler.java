package com.exoticworlds.engine.noise;

import net.minecraft.world.level.levelgen.densityfunction.DensityBuffer;
import net.minecraft.world.level.levelgen.densityfunction.DensitySampler;
import net.minecraft.world.level.levelgen.densityfunction.DensityVolume;
import net.minecraft.world.level.levelgen.densityfunction.SamplerContext;

public record ShiftSampler(CompiledOctaves octaves, double yScale, boolean isTransposed)
        implements DensitySampler {
    @Override
    public void sampleVolume(SamplerContext context, DensityBuffer outputBuffer, DensityVolume volume) {
        DensitySampler.sampleVolumeNaive(context, outputBuffer, volume, this);
    }

    @Override
    public float sampleValue(SamplerContext context, int blockX, int blockY, int blockZ) {
        float value = this.isTransposed
                ? this.octaves.sample(blockZ, blockX, 0.0)
                : this.octaves.sample(blockX, blockY * this.yScale, blockZ);
        return value * ShiftKind.AMPLITUDE_BLOCKS;
    }
}
