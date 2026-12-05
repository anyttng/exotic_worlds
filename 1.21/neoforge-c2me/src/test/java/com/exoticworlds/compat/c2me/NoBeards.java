package com.exoticworlds.compat.c2me;

import java.util.Arrays;

import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.DensityFunctions;

final class NoBeards {
    static final DensityFunctions.BeardifierOrMarker NONE = new DensityFunctions.BeardifierOrMarker() {
        @Override
        public double compute(DensityFunction.FunctionContext context) {
            return 0.0;
        }

        @Override
        public void fillArray(double[] values, DensityFunction.ContextProvider contexts) {
            Arrays.fill(values, 0.0);
        }

        @Override
        public double minValue() {
            return 0.0;
        }

        @Override
        public double maxValue() {
            return 0.0;
        }
    };

    private NoBeards() {
    }
}
