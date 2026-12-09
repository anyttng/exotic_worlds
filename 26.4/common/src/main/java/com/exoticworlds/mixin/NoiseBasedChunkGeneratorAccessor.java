package com.exoticworlds.mixin;

import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.util.context.ContextMap;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.biome.NoiseBiomeResolver;
import net.minecraft.world.level.chunk.CarvingMask;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseChunk;
import net.minecraft.world.level.levelgen.NoiseSettings;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.VerticalAnchor;
import net.minecraft.world.level.levelgen.blending.Blender;
import net.minecraft.world.level.levelgen.densityfunction.DensityVolume;

@Mixin(NoiseBasedChunkGenerator.class)
public interface NoiseBasedChunkGeneratorAccessor {
    @Invoker("chunkVolume")
    static DensityVolume exotic_worlds$chunkVolume(ChunkAccess chunk, NoiseSettings noiseSettings) {
        throw new AssertionError();
    }

    @Invoker("createNoiseChunk")
    NoiseChunk exotic_worlds$createNoiseChunk(RandomState randomState, DensityVolume chunkVolume,
            ContextMap chunkSamplerFields);

    @Invoker("generateCarvingMask")
    @Nullable CarvingMask exotic_worlds$generateCarvingMask(ChunkAccess chunk, Blender blender,
            RandomState randomState, @Nullable WorldGenRegion carverBiomeRegion,
            NoiseBiomeResolver noiseBiomeResolver, LevelHeightAccessor heightAccessor,
            VerticalAnchor.Context verticalAnchorContext);
}
