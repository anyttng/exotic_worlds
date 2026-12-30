package com.exoticworlds.shape.cuboid.noise;

import com.exoticworlds.engine.noise.ShiftKind;

import net.minecraft.core.Holder;
import net.minecraft.world.level.levelgen.densityfunction.DensityBuffer;
import net.minecraft.world.level.levelgen.densityfunction.DensitySampler;
import net.minecraft.world.level.levelgen.densityfunction.DensityVolume;
import net.minecraft.world.level.levelgen.densityfunction.SamplerContext;
import net.minecraft.world.level.levelgen.synth.NormalNoise;

record CuboidShiftSampler(Holder<NormalNoise> noise, boolean isTransposed, CuboidOctaves octaves,
        float range) implements DensitySampler {
    private static final double PLANE = 0.0;

    @Override
    public void sampleVolume(SamplerContext context, DensityBuffer outputBuffer, DensityVolume volume) {
        DensitySampler.sampleVolumeNaive(context, outputBuffer, volume, this);
    }

    @Override
    public float sampleValue(SamplerContext context, int blockX, int blockY, int blockZ) {
        float value = this.isTransposed
                ? this.octaves.sampleSecond(blockX, PLANE, blockZ)
                : this.octaves.sample(blockX, PLANE, blockZ);
        return value * ShiftKind.AMPLITUDE_BLOCKS;
    }
}
