package com.exoticworlds.shape.cuboid.stretch.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.shape.cuboid.stretch.client.HeldChunks;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

import it.unimi.dsi.fastutil.longs.LongList;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.ChunkPos;

@Mixin(SectionRenderDispatcher.RenderSection.class)
public class RenderSectionMixin {
    @WrapOperation(
            method = "hasAllNeighbors",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/renderer/chunk/SectionRenderDispatcher$RenderSection;"
                            + "doesChunkExistAt(Lnet/minecraft/core/BlockPos;)Z"))
    private boolean exotic_worlds$askWhereTheNeighborStands(SectionRenderDispatcher.RenderSection section,
            BlockPos neighborOrigin, Operation<Boolean> original) {
        if (original.call(section, neighborOrigin)) {
            return true;
        }

        BlockPos origin = section.getOrigin();
        LongList seats = HeldChunks.seatsOfAbsentNeighbor(SectionPos.blockToSectionCoord(origin.getX()),
                SectionPos.blockToSectionCoord(origin.getZ()),
                SectionPos.blockToSectionCoord(neighborOrigin.getX()),
                SectionPos.blockToSectionCoord(neighborOrigin.getZ()));
        for (int index = 0; index < seats.size(); index++) {
            ChunkPos seat = new ChunkPos(seats.getLong(index));
            if (original.call(section, new BlockPos(seat.getMinBlockX(), neighborOrigin.getY(), seat.getMinBlockZ()))) {
                return true;
            }
        }

        return false;
    }
}
