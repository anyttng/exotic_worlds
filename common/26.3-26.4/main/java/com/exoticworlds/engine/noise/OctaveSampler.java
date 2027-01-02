package com.exoticworlds.engine.noise;

import com.exoticworlds.core.feature.noise.NoiseOffset;

import net.minecraft.world.level.levelgen.densityfunction.DensityBuffer;
import net.minecraft.world.level.levelgen.densityfunction.DensitySampler;
import net.minecraft.world.level.levelgen.densityfunction.DensityVolume;
import net.minecraft.world.level.levelgen.densityfunction.SamplerContext;

public record OctaveSampler(CompiledOctaves octaves, double yScale, NoiseOffset offset)
        implements DensitySampler {
    @Override
    public void sampleVolume(SamplerContext context, DensityBuffer outputBuffer, DensityVolume volume) {
        outputBuffer.fill(0.0F);
        this.octaves.addToVolume(outputBuffer, volume, this.yScale);
        float offset = (float) this.offset.get();
        for (int index = 0; index < volume.size(); index++) {
            outputBuffer.addTo(index, offset);
        }
    }

    @Override
    public float sampleValue(SamplerContext context, int blockX, int blockY, int blockZ) {
        return this.octaves.sample(blockX, blockY * this.yScale, blockZ)
                + (float) this.offset.get();
    }
}
