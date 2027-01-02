package com.exoticworlds.mixin;

import java.util.List;
import java.util.concurrent.CompletableFuture;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.core.world.shape.CarriedShape;
import com.exoticworlds.core.gen.GeneratorShapes;
import com.exoticworlds.engine.gen.structure.AddedStructureStarts;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;

import net.minecraft.core.HolderGetter;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.densityfunction.SamplerContext;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

@Mixin(ChunkGenerator.class)
public class ChunkGeneratorAddedStartsMixin {
    @ModifyReturnValue(method = "createStructures", at = @At("RETURN"))
    private CompletableFuture<ChunkAccess> exotic_worlds$generateAddedStarts(CompletableFuture<ChunkAccess> original,
            HolderGetter.Provider registryAccess, ChunkGeneratorStructureState state,
            StructureManager structureManager, ChunkAccess centerChunk,
            StructureTemplateManager structureTemplateManager, ResourceKey<Level> level) {
        ChunkGenerator generator = (ChunkGenerator) (Object) this;
        CarriedShape carried = GeneratorShapes.getCarriedShape(generator);
        if (carried == null) {
            return original;
        }

        List<StructureSet.StructureSelectionEntry> added = AddedStructureStarts.of(state,
                ((StructureManagerAccessor) structureManager).exotic_worlds$getStructureCheck(), carried, level)
                .getEntriesAt(centerChunk.getPos());
        if (added.isEmpty()) {
            return original;
        }

        return original.thenApply(chunk -> {
            Climate.Sampler climateSampler =
                    state.randomState().createClimateSampler(SamplerContext.builder().enableCaches().build());
            for (StructureSet.StructureSelectionEntry entry : added) {
                if (structureManager.getStartForStructure(entry.structure().value(), chunk) != null) {
                    continue;
                }

                StructureStart start = StructureSetAccessor.exotic_worlds$tryGenerateStructure(entry.structure(),
                        generator, registryAccess, state.randomState(), structureTemplateManager,
                        state.getLevelSeed(), chunk.getPos(), chunk, level, climateSampler);
                if (start != null) {
                    structureManager.setStartForStructure(start.getStructure(), start, chunk);
                }
            }

            return chunk;
        });
    }
}
