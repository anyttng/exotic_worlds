package com.exoticworlds.compat.apprenticecodex.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.core.fold.WorldLoopAttachments;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacement;

@Mixin(targets = "jp.aquafactory.apprenticecodex.spell.searchbeacon.SearchBeaconSearchService$FallbackSearchTask",
        remap = false)
public abstract class FallbackSearchTaskMixin {
    @WrapOperation(method = "advance", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/levelgen/structure/placement/StructurePlacement;isStructureChunk(Lnet/minecraft/world/level/chunk/ChunkGeneratorStructureState;II)Z"))
    private boolean exotic_worlds$askAboutTheFoldedChunk(StructurePlacement placement,
            ChunkGeneratorStructureState state, int chunkX, int chunkZ, Operation<Boolean> original,
            @Local(argsOnly = true) ServerLevel level) {
        ChunkPos folded = WorldLoopAttachments.getFold(level).fold(new ChunkPos(chunkX, chunkZ));
        return original.call(placement, state, folded.x, folded.z);
    }
}
