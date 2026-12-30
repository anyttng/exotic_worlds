package com.exoticworlds.engine.noise;

import com.exoticworlds.accessors.ContextOctavesHolder;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.engine.mechanics.ShapeMechanics;

import net.minecraft.world.level.levelgen.synth.Noise;
import net.minecraft.world.level.levelgen.synth.NoiseStack;

public final class ContextScaledNoise {
    public static float sample(WorldFold fold, Noise noise, double scale, double x, double y, double z) {
        return octavesFor(fold, noise, scale).sample(x, y, z);
    }

    private static ContextOctaves octavesFor(WorldFold fold, Noise noise, double scale) {
        NoiseStack stack = FoldedSamplers.getStack(noise);
        ContextOctavesHolder holder = (ContextOctavesHolder) (Object) stack;
        ContextOctaves held = holder.exotic_worlds$getContextOctaves();
        if (held != null && held.isCompiledFor(fold, scale)) {
            return held;
        }

        ContextOctaves built = new ContextOctaves(fold, scale,
                ShapeMechanics.of(fold).getNoise().compileContextOctaves(scale, stack));
        holder.exotic_worlds$setContextOctaves(built);
        return built;
    }

    private ContextScaledNoise() {
    }
}
