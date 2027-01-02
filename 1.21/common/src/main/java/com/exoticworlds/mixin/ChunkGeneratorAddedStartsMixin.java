package com.exoticworlds.mixin;

import java.util.List;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.exoticworlds.core.world.shape.CarriedShape;
import com.exoticworlds.core.gen.GeneratorShapes;
import com.exoticworlds.engine.gen.structure.AddedStructureStarts;

import net.minecraft.SharedConstants;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.structure.StructureCheck;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

@Mixin(ChunkGenerator.class)
public class ChunkGeneratorAddedStartsMixin {
    @Inject(method = "createStructures", at = @At("RETURN"))
    private void exotic_worlds$generateAddedStarts(RegistryAccess registryAccess, ChunkGeneratorStructureState state,
            StructureManager structureManager, ChunkAccess centerChunk,
            StructureTemplateManager structureTemplateManager, CallbackInfo callback) {
        if (SharedConstants.DEBUG_DISABLE_STRUCTURES) {
            return;
        }

        ChunkGenerator generator = (ChunkGenerator) (Object) this;
        CarriedShape carried = GeneratorShapes.getCarriedShape(generator);
        if (carried == null) {
            return;
        }

        ChunkPos chunk = centerChunk.getPos();
        SectionPos section = SectionPos.bottomOf(centerChunk);
        StructureCheck check = ((StructureManagerAccessor) structureManager).exotic_worlds$getStructureCheck();
        List<StructureSet.StructureSelectionEntry> added = AddedStructureStarts.of(state, check, carried,
                ((StructureCheckAccessor) check).exotic_worlds$getDimension()).getEntriesAt(chunk);
        if (added.isEmpty()) {
            return;
        }

        for (StructureSet.StructureSelectionEntry entry : added) {
            StructureStart existing = structureManager.getStartForStructure(section, entry.structure().value(),
                    centerChunk);
            if (existing != null && existing.isValid()) {
                continue;
            }

            ((ChunkGeneratorAccessor) generator).exotic_worlds$tryGenerateStructure(entry, structureManager, registryAccess,
                    state.randomState(), structureTemplateManager, state.getLevelSeed(), centerChunk, chunk, section);
        }
    }
}
