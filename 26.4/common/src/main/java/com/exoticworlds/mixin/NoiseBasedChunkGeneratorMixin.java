package com.exoticworlds.mixin;

import java.util.List;
import java.util.Set;

import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.BinderOrder;
import com.exoticworlds.accessors.FoldSource;
import com.exoticworlds.accessors.FoldedClimateSampler;
import com.exoticworlds.core.gen.GeneratorShapes;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.engine.gen.SpawnSearch;
import com.exoticworlds.engine.noise.GenerationFoldContext;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseColumn;
import net.minecraft.world.level.levelgen.NoiseSettings;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.SpawnTargetPoint;
import net.minecraft.world.level.levelgen.blending.Blender;
import net.minecraft.world.level.levelgen.densityfunction.DensityFunction;
import net.minecraft.world.level.levelgen.densityfunction.DensitySamplerSet;

@Mixin(NoiseBasedChunkGenerator.class)
public class NoiseBasedChunkGeneratorMixin {
    @Unique
    private static final String BUILD_TERRAIN_ON_WORKER = "buildTerrain("
            + "Lnet/minecraft/world/level/chunk/ChunkAccess;"
            + "Lnet/minecraft/world/level/levelgen/blending/Blender;"
            + "Lnet/minecraft/world/level/levelgen/RandomState;"
            + "Lnet/minecraft/world/level/StructureManager;"
            + "Lnet/minecraft/server/level/WorldGenRegion;"
            + "Ljava/util/Set;"
            + "Lnet/minecraft/world/level/levelgen/NoiseSettings;)"
            + "Lnet/minecraft/world/level/chunk/ChunkAccess;";

    @ModifyExpressionValue(
            method = "createNoiseChunk",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/levelgen/NoiseRouter;finalDensity()"
                            + "Lnet/minecraft/world/level/levelgen/densityfunction/DensityFunction;"))
    private DensityFunction exotic_worlds$fillUnderTheCeiling(DensityFunction finalDensity,
            @Local(argsOnly = true) RandomState randomState) {
        if (GeneratorShapes.getWrappedFold((NoiseBasedChunkGenerator) (Object) this) == null) {
            return finalDensity;
        }

        return randomState.router.finalDensity();
    }

    @WrapMethod(method = BUILD_TERRAIN_ON_WORKER, order = BinderOrder.FOLD)
    private ChunkAccess exotic_worlds$bindWhileBuildingTerrain(ChunkAccess chunk, Blender blender,
            RandomState randomState, StructureManager structureManager, @Nullable WorldGenRegion carverBiomeRegion,
            Set<Holder<Biome>> possibleBiomes, NoiseSettings noiseSettings, Operation<ChunkAccess> original) {
        WorldFold fold = GeneratorShapes.getFold((NoiseBasedChunkGenerator) (Object) this);
        try (GenerationFoldContext.Context.FoldScope _ =
                GenerationFoldContext.getContext().withFold(fold, chunk.getPos())) {
            return original.call(chunk, blender, randomState, structureManager, carverBiomeRegion, possibleBiomes,
                    noiseSettings);
        }
    }

    @ModifyExpressionValue(
            method = BUILD_TERRAIN_ON_WORKER,
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/levelgen/NoiseRouter;createClimateSampler("
                            + "Lnet/minecraft/world/level/levelgen/densityfunction/DensitySamplerSet;)"
                            + "Lnet/minecraft/world/level/biome/Climate$Sampler;"))
    private Climate.Sampler exotic_worlds$stampTheFold(Climate.Sampler sampler,
            @Local(argsOnly = true) RandomState randomState) {
        WorldFold fold = ((FoldSource) (Object) randomState).exotic_worlds$getWrappedFold();
        if (fold != null) {
            ((FoldedClimateSampler) (Object) sampler).exotic_worlds$setFold(fold);
        }

        return sampler;
    }

    @WrapMethod(method = "getBaseColumn", order = BinderOrder.FOLD)
    private NoiseColumn exotic_worlds$bindWhileReadingColumn(int blockX, int blockZ,
            LevelHeightAccessor heightAccessor, RandomState randomState, Operation<NoiseColumn> original) {
        WorldFold fold = GeneratorShapes.getFold((NoiseBasedChunkGenerator) (Object) this);
        ChunkPos columnChunk =
                new ChunkPos(SectionPos.blockToSectionCoord(blockX), SectionPos.blockToSectionCoord(blockZ));
        try (GenerationFoldContext.Context.FoldScope _ =
                GenerationFoldContext.getContext().withFold(fold, columnChunk)) {
            return original.call(blockX, blockZ, heightAccessor, randomState);
        }
    }

    @WrapOperation(
            method = "getOrigin",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/levelgen/NoiseSpawnFinder;findSpawnPosition(Ljava/util/List;"
                            + "Lnet/minecraft/world/level/levelgen/densityfunction/DensitySamplerSet;)"
                            + "Lnet/minecraft/core/BlockPos;"))
    private BlockPos exotic_worlds$searchOverTheSurface(List<SpawnTargetPoint> targetPoints, DensitySamplerSet samplers,
            Operation<BlockPos> original) {
        return SpawnSearch.overSurface((NoiseBasedChunkGenerator) (Object) this,
                () -> original.call(targetPoints, samplers));
    }

    @ModifyReturnValue(method = "getOrigin", at = @At("RETURN"))
    private ChunkPos exotic_worlds$originInsideBounds(ChunkPos origin) {
        return GeneratorShapes.getFold((NoiseBasedChunkGenerator) (Object) this).fold(origin);
    }
}
