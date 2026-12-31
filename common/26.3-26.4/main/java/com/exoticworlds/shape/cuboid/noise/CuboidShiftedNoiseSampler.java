package com.exoticworlds.shape.cuboid.noise;

import net.minecraft.world.level.levelgen.densityfunction.DensityBuffer;
import net.minecraft.world.level.levelgen.densityfunction.DensitySampler;
import net.minecraft.world.level.levelgen.densityfunction.DensityVolume;
import net.minecraft.world.level.levelgen.densityfunction.SamplerContext;

record CuboidShiftedNoiseSampler(CuboidOctaves octaves, CuboidWarp warp, double yScale,
        DensitySampler shiftY) implements DensitySampler {
    @Override
    public void sampleVolume(SamplerContext context, DensityBuffer outputBuffer, DensityVolume volume) {
        DensitySampler.sampleVolumeNaive(context, outputBuffer, volume, this);
    }

    @Override
    public float sampleValue(SamplerContext context, int blockX, int blockY, int blockZ) {
        return this.warp.sample(this.octaves, blockX,
                blockY * this.yScale + this.shiftY.sampleValue(context, blockX, blockY, blockZ), blockZ);
    }
}
