package com.exoticworlds.engine.noise;

import org.jspecify.annotations.Nullable;

import net.minecraft.world.level.levelgen.densityfunction.DensityBuffer;
import net.minecraft.world.level.levelgen.densityfunction.DensityVolume;

public interface CompiledOctaves {
    float sample(double x, double y, double z);

    boolean isIndexable();

    default void addToVolume(DensityBuffer buffer, DensityVolume volume, double yScale) {
        int index = 0;
        for (int z = 0; z < volume.sizeZ(); z++) {
            int blockZ = volume.blockZ(z);
            for (int x = 0; x < volume.sizeX(); x++) {
                int blockX = volume.blockX(x);
                for (int y = 0; y < volume.sizeY(); y++) {
                    buffer.addTo(index++, sample(blockX, volume.blockY(y) * yScale, blockZ));
                }
            }
        }
    }

    static double layerScale(double scale, double @Nullable [] layerFactors, int layer, double frequency) {
        return layerFactors == null ? scale * frequency : scale * layerFactors[layer] * frequency;
    }
}
