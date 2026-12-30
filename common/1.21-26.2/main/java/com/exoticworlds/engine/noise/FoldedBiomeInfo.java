package com.exoticworlds.engine.noise;

import com.exoticworlds.accessors.SimplexStack;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.engine.noise.GenerationFoldContext.Context;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.biome.Biome;

public final class FoldedBiomeInfo {
    @SuppressWarnings("removal")
    public static double sample(Context generation, WorldFold fold, double divisor, int x, int z) {
        double scale = 1.0 / divisor;
        if (((SimplexStack) (Object) Biome.BIOME_INFO_NOISE).exotic_worlds$canCarry(fold, scale)) {
            try (Context.ScaleScope scope = generation.withScale(scale)) {
                return Biome.BIOME_INFO_NOISE.getValue(x, z, false);
            }
        }

        BlockPos folded = fold.fold(new BlockPos(x, 0, z));
        try (Context.BindingScope bindingScope = generation.unbound()) {
            return Biome.BIOME_INFO_NOISE.getValue(folded.getX() / divisor, folded.getZ() / divisor, false);
        }
    }

    private FoldedBiomeInfo() {
    }
}
