package com.exoticworlds.engine.noise;

import net.minecraft.world.level.levelgen.synth.SimplexNoise;

final class SimplexReads {
    static double get(SimplexNoise noise, double x, double z) {
        return noise.getValue(x, z);
    }

    private SimplexReads() {
    }
}
