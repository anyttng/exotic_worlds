package com.exoticworlds.compat.apprenticecodex.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import com.exoticworlds.core.fold.WorldLoopAttachments;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;

import jp.aquafactory.apprenticecodex.spell.searchbeacon.SearchBeaconSearchService;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;

@Mixin(value = SearchBeaconSearchService.class, remap = false)
public class SearchBeaconSearchServiceMixin {
    @ModifyVariable(method = "tryResolveLocatedStructure", at = @At("HEAD"), argsOnly = true)
    private static ChunkPos exotic_worlds$candidateIntoTheBounds(ChunkPos candidate,
            @Local(argsOnly = true) ServerLevel level) {
        return WorldLoopAttachments.getFold(level).fold(candidate);
    }

    @ModifyExpressionValue(method = "tryResolveLocatedStructure", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/levelgen/structure/BoundingBox;getCenter()Lnet/minecraft/core/BlockPos;"))
    private static BlockPos exotic_worlds$centerBesideBeacon(BlockPos center,
            @Local(argsOnly = true) ServerLevel level, @Local(argsOnly = true) BlockPos origin) {
        return WorldLoopAttachments.getFold(level).nearestCopy(origin, center);
    }
}
