package com.exoticworlds.engine.gen;

import java.util.stream.Stream;

import net.minecraft.core.Holder;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.StructureSet;

public final class FlatStructureStates {
    private static final ChunkPos ORIGIN = new ChunkPos(0, 0);

    private FlatStructureStates() {
    }

    public static ChunkGeneratorStructureState createAtZero(RandomState randomState, long seed, BiomeSource biomeSource,
            Stream<Holder<StructureSet>> structureSets) {
        return ChunkGeneratorStructureState.createForFlat(randomState, seed, ORIGIN, biomeSource, structureSets);
    }
}
