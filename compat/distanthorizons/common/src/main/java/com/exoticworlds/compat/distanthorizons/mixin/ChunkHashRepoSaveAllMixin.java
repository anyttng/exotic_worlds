package com.exoticworlds.compat.distanthorizons.mixin;

import java.util.Map;

import org.spongepowered.asm.mixin.Mixin;

import com.exoticworlds.compat.distanthorizons.DhKeys;
import com.exoticworlds.compat.distanthorizons.DhRepoLevel;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.seibel.distanthorizons.core.pos.DhChunkPos;
import com.seibel.distanthorizons.core.sql.repo.ChunkHashRepo;

@Mixin(ChunkHashRepo.class)
public class ChunkHashRepoSaveAllMixin {
    @WrapMethod(method = "saveAll(Ljava/util/Map;)V")
    private void exotic_worlds$foldEveryHashKey(Map<DhChunkPos, Integer> chunkHashByPos, Operation<Void> original) {
        original.call(DhKeys.foldChunkKeys(DhRepoLevel.getLattice(this), chunkHashByPos));
    }
}
