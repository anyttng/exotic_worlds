package com.exoticworlds.shape.flat.noise;

import com.exoticworlds.shape.flat.fold.TranslationLattice;

import net.minecraft.core.Vec3i;
import net.minecraft.world.level.levelgen.densityfunction.DensityBuffer;
import net.minecraft.world.level.levelgen.densityfunction.DensitySampler;
import net.minecraft.world.level.levelgen.densityfunction.DensityVolume;
import net.minecraft.world.level.levelgen.densityfunction.DistanceMetric;
import net.minecraft.world.level.levelgen.densityfunction.SamplerContext;

record LatticeDistanceSampler(TranslationLattice lattice, Vec3i point, DistanceMetric metric)
        implements DensitySampler {
    @Override
    public void sampleVolume(SamplerContext context, DensityBuffer outputBuffer, DensityVolume volume) {
        DensitySampler.sampleVolumeNaive(context, outputBuffer, volume, this);
    }

    @Override
    public float sampleValue(SamplerContext context, int blockX, int blockY, int blockZ) {
        int deltaX = this.lattice.foldX(this.point.getX(), this.point.getZ()) - this.lattice.foldX(blockX, blockZ);
        int deltaZ = this.lattice.foldZ(this.point.getZ()) - this.lattice.foldZ(blockZ);
        int laps = this.lattice.nearestZLaps(deltaX, deltaZ);
        return this.metric.compute(this.lattice.nearestDeltaX(deltaX, laps), this.point.getY() - blockY,
                this.lattice.nearestDeltaZ(deltaZ, laps));
    }
}
