package com.exoticworlds.shape.cuboid.noise;

import org.jspecify.annotations.Nullable;

import com.exoticworlds.core.fold.cuboid.CuboidFold;
import com.exoticworlds.engine.mechanics.ShapeNoise;
import com.exoticworlds.engine.noise.CompiledOctaves;
import com.exoticworlds.engine.noise.NoiseFrame;
import com.exoticworlds.engine.noise.cuboid.CuboidOctaves;

import net.minecraft.world.level.levelgen.synth.NoiseStack;

public record CuboidNoise(CuboidFold fold) implements ShapeNoise {
    @Override
    public CompiledOctaves compileOctaves(NoiseFrame frame, double scale, double @Nullable [] layerFactors,
            NoiseStack stack) {
        if (!frame.isDefault()) {
            throw new IllegalArgumentException("A cuboid samples noise in the default frame only, got " + frame);
        }

        return CuboidOctaves.compile(this.fold.getCuboidAtlas(), scale, frame.boxDivisors(), layerFactors, stack);
    }

    @Override
    public CompiledOctaves compileContextOctaves(double scale, NoiseStack stack) {
        return compileOctaves(NoiseFrame.UNDECLARED, scale, null, stack);
    }
}
