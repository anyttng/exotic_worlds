package com.exoticworlds.shape.cuboid.noise;

import com.exoticworlds.core.fold.WorldFold;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.densityfunction.DensityBuffer;
import net.minecraft.world.level.levelgen.densityfunction.DensitySampler;
import net.minecraft.world.level.levelgen.densityfunction.DensityVolume;
import net.minecraft.world.level.levelgen.densityfunction.DistanceMetric;
import net.minecraft.world.level.levelgen.densityfunction.SamplerContext;

record CuboidDistanceSampler(WorldFold fold, BlockPos point, DistanceMetric metric)
        implements DensitySampler {
    @Override
    public void sampleVolume(SamplerContext context, DensityBuffer outputBuffer, DensityVolume volume) {
        DensitySampler.sampleVolumeNaive(context, outputBuffer, volume, this);
    }

    @Override
    public float sampleValue(SamplerContext context, int blockX, int blockY, int blockZ) {
        BlockPos copy = this.fold.nearestCopy(new BlockPos(blockX, blockY, blockZ), this.point);
        return this.metric.compute(copy.getX() - blockX, copy.getY() - blockY, copy.getZ() - blockZ);
    }
}
