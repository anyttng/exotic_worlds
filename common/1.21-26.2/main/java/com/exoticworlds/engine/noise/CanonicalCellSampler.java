package com.exoticworlds.engine.noise;

import org.jspecify.annotations.Nullable;

import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.engine.mechanics.ShapeMechanics;
import com.exoticworlds.engine.noise.GenerationFoldContext.Context;

import net.minecraft.world.level.levelgen.DensityFunction;

public final class CanonicalCellSampler {
    public interface Sample {
        double at(DensityFunction.FunctionContext cell);
    }

    private record Held(WorldFold fold, AquiferCellGrid grid) {
    }

    private final int vanillaCellWidthBlocks;

    private @Nullable Held held;

    public CanonicalCellSampler(int vanillaCellWidthBlocks) {
        this.vanillaCellWidthBlocks = vanillaCellWidthBlocks;
    }

    public double sample(DensityFunction.FunctionContext cell, int blockX, int blockZ, Sample sample) {
        Context generation = GenerationFoldContext.wrappedContext();
        if (generation == null) {
            return sample.at(cell);
        }

        WorldFold fold = generation.getFold();
        Held held = this.held;
        if (held == null || held.fold() != fold) {
            held = new Held(fold, ShapeMechanics.of(fold).createAquiferCellGrid(this.vanillaCellWidthBlocks));
            this.held = held;
        }

        try (Context.DivisorScope divisorScope = held.grid().divide(generation)) {
            return sample.at(QuantizedCoordinates.inBlocks(held.grid(), blockX, cell.blockY(), blockZ));
        }
    }
}
