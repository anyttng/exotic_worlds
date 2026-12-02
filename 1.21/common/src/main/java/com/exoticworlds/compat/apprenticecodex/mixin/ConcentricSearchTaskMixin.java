package com.exoticworlds.compat.apprenticecodex.mixin;

import java.util.ArrayList;
import java.util.List;

import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.fold.WorldLoopAttachments;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;

@Mixin(targets = "jp.aquafactory.apprenticecodex.spell.searchbeacon.SearchBeaconSearchService$ConcentricSearchTask",
        remap = false)
public abstract class ConcentricSearchTaskMixin {
    @ModifyExpressionValue(method = "<init>", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/chunk/ChunkGeneratorStructureState;getRingPositionsFor(Lnet/minecraft/world/level/levelgen/structure/placement/ConcentricRingsStructurePlacement;)Ljava/util/List;"))
    private @Nullable List<ChunkPos> exotic_worlds$ringsBesideBeacon(@Nullable List<ChunkPos> positions,
            @Local(argsOnly = true) ServerLevel level, @Local(argsOnly = true) BlockPos origin) {
        if (positions == null) {
            return null;
        }

        WorldFold fold = WorldLoopAttachments.getFold(level);
        ChunkPos originChunk = new ChunkPos(origin);
        List<ChunkPos> seated = new ArrayList<>(positions.size());
        for (ChunkPos position : positions) {
            seated.add(fold.nearestCopy(originChunk, position));
        }

        return seated;
    }
}
