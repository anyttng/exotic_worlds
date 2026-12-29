package com.exoticworlds.shape.flat.noise;

import com.exoticworlds.engine.noise.CompiledOctaves;
import com.exoticworlds.engine.noise.SlotAxes;
import com.exoticworlds.engine.noise.periodic.PeriodicLattice;
import com.exoticworlds.engine.noise.periodic.PeriodicNoiseSampler;

import net.minecraft.world.level.levelgen.densityfunction.DensityBuffer;
import net.minecraft.world.level.levelgen.densityfunction.DensityVolume;

public final class PeriodicOctaves implements CompiledOctaves {
    private final SlotAxes axes;

    private final PeriodicLattice[] lattices;

    private final double[] frequencies;

    private final float[] amplitudes;

    PeriodicOctaves(SlotAxes axes, PeriodicLattice[] lattices, double[] frequencies, float[] amplitudes) {
        this.axes = axes;
        this.lattices = lattices;
        this.frequencies = frequencies;
        this.amplitudes = amplitudes;
    }

    @Override
    public float sample(double x, double y, double z) {
        float value = 0.0F;
        for (int i = 0; i < this.lattices.length; i++) {
            float octave = PeriodicOctaveSampler.octave(this.axes, this.lattices[i], this.frequencies[i], x, y, z);
            value += this.amplitudes[i] * octave;
        }

        return value;
    }

    @Override
    public void addToVolume(DensityBuffer buffer, DensityVolume volume, double yScale) {
        for (int i = 0; i < this.lattices.length; i++) {
            if (canWalkColumns(this.lattices[i])) {
                PeriodicNoiseSampler.addColumnsToVolume(this.lattices[i], this.frequencies[i], this.amplitudes[i],
                        yScale, buffer, volume);
            } else {
                addPointsToVolume(i, buffer, volume, yScale);
            }
        }
    }

    private boolean canWalkColumns(PeriodicLattice lattice) {
        return this.axes == SlotAxes.DEFAULT && !lattice.isSheared();
    }

    private void addPointsToVolume(int layer, DensityBuffer buffer, DensityVolume volume, double yScale) {
        int index = 0;
        for (int z = 0; z < volume.sizeZ(); z++) {
            int blockZ = volume.blockZ(z);
            for (int x = 0; x < volume.sizeX(); x++) {
                int blockX = volume.blockX(x);
                for (int y = 0; y < volume.sizeY(); y++) {
                    float octave = PeriodicOctaveSampler.octave(this.axes, this.lattices[layer],
                            this.frequencies[layer], blockX, volume.blockY(y) * yScale, blockZ);
                    buffer.addTo(index++, this.amplitudes[layer] * octave);
                }
            }
        }
    }

    @Override
    public boolean isIndexable() {
        for (PeriodicLattice lattice : this.lattices) {
            if (!lattice.isIndexable()) {
                return false;
            }
        }

        return true;
    }
}
