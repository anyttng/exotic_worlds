package com.exoticworlds.mixin;

import java.util.function.Predicate;

import org.spongepowered.asm.mixin.Mixin;

import com.exoticworlds.BinderOrder;
import com.exoticworlds.core.gen.GeneratorShapes;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.engine.noise.GenerationFoldContext;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;

import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

@Mixin(Structure.class)
public class StructureGenerateBindingMixin {
    @WrapMethod(method = "generate", order = BinderOrder.FOLD)
    private StructureStart exotic_worlds$generateOnThisWorldsNoise(
            Holder<Structure> selected,
            ResourceKey<Level> dimension,
            RegistryAccess registryAccess,
            ChunkGenerator chunkGenerator,
            BiomeSource biomeSource,
            Climate.Sampler climateSampler,
            RandomState randomState,
            StructureTemplateManager structureTemplateManager,
            long seed,
            ChunkPos sourceChunkPos,
            int references,
            LevelHeightAccessor heightAccessor,
            Predicate<Holder<Biome>> validBiome,
            Operation<StructureStart> original) {
        WorldFold fold = GeneratorShapes.getWrappedFold(chunkGenerator);
        if (fold == null) {
            return original.call(selected, dimension, registryAccess, chunkGenerator, biomeSource, climateSampler,
                    randomState, structureTemplateManager, seed, sourceChunkPos, references, heightAccessor,
                    validBiome);
        }

        try (GenerationFoldContext.Context.FoldScope _ = GenerationFoldContext.getContext().withFold(fold)) {
            return original.call(selected, dimension, registryAccess, chunkGenerator, biomeSource, climateSampler,
                    randomState, structureTemplateManager, seed, sourceChunkPos, references, heightAccessor,
                    validBiome);
        }
    }
}
