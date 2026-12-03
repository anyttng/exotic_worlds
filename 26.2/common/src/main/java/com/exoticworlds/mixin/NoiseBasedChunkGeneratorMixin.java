package com.exoticworlds.mixin;

import java.util.OptionalInt;
import java.util.Set;
import java.util.function.Predicate;

import org.apache.commons.lang3.mutable.MutableObject;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;

import com.exoticworlds.BinderOrder;
import com.exoticworlds.accessors.BaseHeightsHolder;
import com.exoticworlds.core.gen.GeneratorShapes;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.engine.gen.BaseHeights;
import com.exoticworlds.engine.noise.GenerationFoldContext;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;

import net.minecraft.core.Holder;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.WorldGenerationContext;
import net.minecraft.world.level.levelgen.blending.Blender;

@Mixin(NoiseBasedChunkGenerator.class)
public class NoiseBasedChunkGeneratorMixin {
    @WrapMethod(method = "doFill", order = BinderOrder.FOLD)
    private ChunkAccess exotic_worlds$bindWhileFilling(
            Blender blender,
            StructureManager structureManager,
            RandomState randomState,
            ChunkAccess centerChunk,
            int cellYMin,
            int cellCountY,
            Operation<ChunkAccess> original) {
        WorldFold fold = GeneratorShapes.getFold((NoiseBasedChunkGenerator) (Object) this);
        try (GenerationFoldContext.Context.FoldScope _ =
                GenerationFoldContext.getContext().withFold(fold, centerChunk.getPos())) {
            return original.call(blender, structureManager, randomState, centerChunk, cellYMin, cellCountY);
        }
    }

    @WrapMethod(method = "doCreateBiomes", order = BinderOrder.FOLD)
    private void exotic_worlds$bindWhileCreatingBiomes(
            Blender blender,
            RandomState randomState,
            StructureManager structureManager,
            ChunkAccess protoChunk,
            Operation<Void> original) {
        WorldFold fold = GeneratorShapes.getFold((NoiseBasedChunkGenerator) (Object) this);
        try (GenerationFoldContext.Context.FoldScope _ =
                GenerationFoldContext.getContext().withFold(fold, protoChunk.getPos())) {
            original.call(blender, randomState, structureManager, protoChunk);
        }
    }

    @WrapMethod(
            method = "buildSurface(Lnet/minecraft/world/level/chunk/ChunkAccess;"
                    + "Lnet/minecraft/world/level/levelgen/WorldGenerationContext;"
                    + "Lnet/minecraft/world/level/levelgen/RandomState;Lnet/minecraft/world/level/StructureManager;"
                    + "Lnet/minecraft/world/level/biome/BiomeManager;Lnet/minecraft/world/level/levelgen/blending/Blender;"
                    + "Ljava/util/Set;)V",
            order = BinderOrder.FOLD)
    private void exotic_worlds$bindWhileBuildingSurface(
            ChunkAccess protoChunk,
            WorldGenerationContext context,
            RandomState randomState,
            StructureManager structureManager,
            BiomeManager biomeManager,
            Blender blender,
            @Nullable Set<Holder<Biome>> possibleBiomes,
            Operation<Void> original) {
        WorldFold fold = GeneratorShapes.getFold((NoiseBasedChunkGenerator) (Object) this);
        try (GenerationFoldContext.Context.FoldScope _ =
                GenerationFoldContext.getContext().withFold(fold, protoChunk.getPos())) {
            original.call(protoChunk, context, randomState, structureManager, biomeManager, blender, possibleBiomes);
        }
    }

    @WrapMethod(method = "getBaseHeight")
    private int exotic_worlds$readFoldedBaseHeight(int x, int z, Heightmap.Types type, LevelHeightAccessor heightAccessor,
            RandomState randomState, Operation<Integer> original) {
        BaseHeights heights = ((BaseHeightsHolder) (Object) randomState).exotic_worlds$getBaseHeights();
        if (heights == null) {
            return original.call(x, z, type, heightAccessor, randomState);
        }

        return heights.heightAt(x, z, type, () -> original.call(x, z, type, heightAccessor, randomState));
    }

    @WrapMethod(method = "iterateNoiseColumn", order = BinderOrder.FOLD)
    private OptionalInt exotic_worlds$bindWhileReadingColumn(
            LevelHeightAccessor heightAccessor,
            RandomState randomState,
            int blockX,
            int blockZ,
            @Nullable MutableObject<NoiseColumn> columnReference,
            @Nullable Predicate<BlockState> tester,
            Operation<OptionalInt> original) {
        WorldFold fold = GeneratorShapes.getFold((NoiseBasedChunkGenerator) (Object) this);
        ChunkPos columnChunk =
                new ChunkPos(SectionPos.blockToSectionCoord(blockX), SectionPos.blockToSectionCoord(blockZ));
        try (GenerationFoldContext.Context.FoldScope _ =
                GenerationFoldContext.getContext().withFold(fold, columnChunk)) {
            return original.call(heightAccessor, randomState, blockX, blockZ, columnReference, tester);
        }
    }
}
