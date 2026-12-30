package com.exoticworlds.engine.noise;

import net.minecraft.world.level.levelgen.synth.SimplexNoise;

public interface SimplexField {
    boolean canCarry();

    double sample(SimplexNoise noise, double x, double z, boolean shouldUseNoiseStart);
}
