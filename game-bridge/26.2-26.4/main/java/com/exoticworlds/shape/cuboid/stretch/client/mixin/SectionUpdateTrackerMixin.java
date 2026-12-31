package com.exoticworlds.shape.cuboid.stretch.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import com.exoticworlds.shape.cuboid.stretch.client.HeldChunks;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;

import it.unimi.dsi.fastutil.longs.LongList;
import net.minecraft.client.SectionUpdateTracker;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.ChunkPos;

@Mixin(SectionUpdateTracker.class)
public class SectionUpdateTrackerMixin {
    @WrapOperation(
            method = "hasAllNeighbors",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/SectionUpdateTracker;"
                            + "doesChunkExistAt(Lnet/minecraft/client/multiplayer/ClientLevel;J)Z"))
    private boolean exotic_worlds$askWhereTheNeighborStands(SectionUpdateTracker tracker, ClientLevel level,
            long neighborNode, Operation<Boolean> original, @Local(argsOnly = true) long sectionNode) {
        if (original.call(tracker, level, neighborNode)) {
            return true;
        }

        LongList seats = HeldChunks.seatsOfAbsentNeighbor(SectionPos.x(sectionNode), SectionPos.z(sectionNode),
                SectionPos.x(neighborNode), SectionPos.z(neighborNode));
        for (int index = 0; index < seats.size(); index++) {
            long seat = seats.getLong(index);
            if (original.call(tracker, level, SectionPos.asLong(ChunkPos.getX(seat), SectionPos.y(neighborNode),
                    ChunkPos.getZ(seat)))) {
                return true;
            }
        }

        return false;
    }
}
