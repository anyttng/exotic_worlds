package com.exoticworlds.mixin;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.core.fold.WorldLoopAttachments;
import com.exoticworlds.engine.fold.ChunkFrame;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;

import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Heightmap;

@Mixin(WorldGenRegion.class)
public class WorldGenRegionAnyHeightMixin {
    @Shadow
    @Final
    private ServerLevel level;

    @WrapOperation(
            method = "anyHeightMatches",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/level/levelgen/Heightmap;getFirstAvailable(II)I"))
    private int exotic_worlds$firstAvailableInChunkFrame(Heightmap heightmap, int localX, int localZ,
            Operation<Integer> original, @Local ChunkAccess chunk, @Local(name = "x") int x,
            @Local(name = "z") int z) {
        long seated = ChunkFrame.seatColumn(WorldLoopAttachments.getFold(this.level), chunk.getPos(), x, z);
        return original.call(heightmap,
                SectionPos.sectionRelative(BlockPos.getX(seated)), SectionPos.sectionRelative(BlockPos.getZ(seated)));
    }
}
