package com.exoticworlds.engine.gen;

import java.util.function.Predicate;

import org.jspecify.annotations.Nullable;

import com.mojang.datafixers.util.Pair;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.levelgen.RandomState;

public final class BiomeSourceForms {
    public static @Nullable Pair<BlockPos, Holder<Biome>> findBiomeHorizontal(BiomeSource source, int blockX,
            int blockY, int blockZ, int radiusBlocks, Predicate<Holder<Biome>> filter, RandomSource random,
            RandomState randomState) {
        return source.findBiomeHorizontal(blockX, blockY, blockZ, radiusBlocks, filter, random,
                randomState.sampler());
    }

    private BiomeSourceForms() {
    }
}
