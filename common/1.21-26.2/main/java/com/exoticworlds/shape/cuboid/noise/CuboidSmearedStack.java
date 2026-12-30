package com.exoticworlds.shape.cuboid.noise;

import org.jspecify.annotations.Nullable;

import com.exoticworlds.core.fold.cuboid.CuboidAtlas;
import com.exoticworlds.engine.noise.BoxDivisors;
import com.exoticworlds.engine.noise.GenerationFoldContext.Context;
import com.exoticworlds.engine.noise.SmearedField;

import net.minecraft.world.level.levelgen.synth.ImprovedNoise;
import net.minecraft.world.level.levelgen.synth.PerlinNoise;

@SuppressWarnings("ArrayRecordComponent")
record CuboidSmearedStack(@Nullable CuboidOctaves[] octaves) implements SmearedField {
    static CuboidSmearedStack compile(CuboidAtlas atlas, BoxDivisors divisors, PerlinNoise stack, int octaveCount,
            double scale) {
        @Nullable CuboidOctaves[] octaves = new CuboidOctaves[octaveCount];
        double pow = 1.0;
        for (int i = 0; i < octaveCount; i++) {
            ImprovedNoise leaf = stack.getOctaveNoise(i);
            if (leaf != null) {
                octaves[i] = CuboidOctaves.compile(atlas, scale * pow, divisors, leaf);
            }

            pow /= 2.0;
        }

        return new CuboidSmearedStack(octaves);
    }

    @Override
    public double sample(Context context, int blockX, double y, int blockZ, double yScale) {
        double value = 0.0;
        double pow = 1.0;
        for (CuboidOctaves octave : this.octaves) {
            if (octave != null) {
                double octaveY = y * pow;
                value += octave.sample(blockX, PerlinNoise.wrap(octaveY), blockZ, yScale * pow, octaveY, false) / pow;
            }

            pow /= 2.0;
        }

        return value;
    }
}
