package com.exoticworlds.shape.cuboid.stretch.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.shape.cuboid.stretch.client.HeldChunks;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

import it.unimi.dsi.fastutil.longs.LongList;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.ChunkPos;

@Mixin(SectionRenderDispatcher.RenderSection.class)
public class RenderSectionMixin {
    @WrapOperation(
            method = "hasAllNeighbors",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/renderer/chunk/SectionRenderDispatcher$RenderSection;"
                            + "doesChunkExistAt(J)Z"))
    private boolean exotic_worlds$askWhereTheNeighborStands(SectionRenderDispatcher.RenderSection section,
            long neighborNode, Operation<Boolean> original) {
        if (original.call(section, neighborNode)) {
            return true;
        }

        long sectionNode = section.getSectionNode();
        LongList seats = HeldChunks.seatsOfAbsentNeighbor(SectionPos.x(sectionNode), SectionPos.z(sectionNode),
                SectionPos.x(neighborNode), SectionPos.z(neighborNode));
        for (int index = 0; index < seats.size(); index++) {
            long seat = seats.getLong(index);
            if (original.call(section, SectionPos.asLong(ChunkPos.getX(seat), SectionPos.y(neighborNode),
                    ChunkPos.getZ(seat)))) {
                return true;
            }
        }

        return false;
    }
}
