package com.exoticworlds.compat.c2me.mixin;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import com.exoticworlds.accessors.LevelHolder;
import com.exoticworlds.accessors.FoldSource;
import com.exoticworlds.compat.c2me.C2meSeamFold;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.fold.WorldLoopAttachments;
import com.exoticworlds.core.world.ChunkPositions;
import com.ishland.c2me.notickvd.common.PlayerNoTickLoader;
import com.ishland.c2me.rewrites.chunksystem.common.TheChunkSystem;
import com.ishland.flowsched.scheduler.ItemHolder;
import com.ishland.flowsched.scheduler.ItemStatus;
import com.ishland.flowsched.scheduler.ItemTicket;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

import net.minecraft.server.level.ChunkMap;
import net.minecraft.world.level.ChunkPos;

@Mixin(PlayerNoTickLoader.class)
public class PlayerNoTickLoaderMixin {
    @Shadow
    @Final
    private ChunkMap tacs;

    @WrapOperation(
            method = "loadChunk0",
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/ishland/c2me/rewrites/chunksystem/common/TheChunkSystem;addTicket(Ljava/lang/Object;Lcom/ishland/flowsched/scheduler/ItemTicket$TicketType;Ljava/lang/Object;Lcom/ishland/flowsched/scheduler/ItemStatus;Ljava/lang/Runnable;)Lcom/ishland/flowsched/scheduler/ItemHolder;"))
    private ItemHolder<?, ?, ?, ?> exotic_worlds$ticketCanonicalChunk(
            TheChunkSystem chunkSystem,
            Object key,
            ItemTicket.TicketType type,
            Object source,
            ItemStatus<?, ?, ?> status,
            Runnable callback,
            Operation<ItemHolder<?, ?, ?, ?>> original) {
        return original.call(
                chunkSystem, this.exotic_worlds$canonical(chunkSystem, key), type, source, status, callback);
    }

    @WrapOperation(
            method = "removeTicket0",
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/ishland/c2me/rewrites/chunksystem/common/TheChunkSystem;removeTicket(Ljava/lang/Object;Lcom/ishland/flowsched/scheduler/ItemTicket$TicketType;Ljava/lang/Object;Lcom/ishland/flowsched/scheduler/ItemStatus;)V"))
    private void exotic_worlds$untickedCanonicalChunk(
            TheChunkSystem chunkSystem,
            Object key,
            ItemTicket.TicketType type,
            Object source,
            ItemStatus<?, ?, ?> status,
            Operation<Void> original) {
        original.call(chunkSystem, this.exotic_worlds$canonical(chunkSystem, key), type, source, status);
    }

    @Unique
    private Object exotic_worlds$canonical(TheChunkSystem chunkSystem, Object key) {
        WorldFold fold = ((FoldSource) chunkSystem).exotic_worlds$getWrappedFold();
        if (fold == null || !(key instanceof ChunkPos pos)) {
            return key;
        }

        return C2meSeamFold.canonical(fold, ChunkPositions.getX(pos), ChunkPositions.getZ(pos));
    }

    @ModifyVariable(method = "setViewDistance", at = @At("HEAD"), argsOnly = true)
    private int exotic_worlds$clampNoTickViewDistance(int viewDistanceChunks) {
        WorldFold fold =
                WorldLoopAttachments.getWrappedFold(((LevelHolder) (Object) this.tacs).exotic_worlds$getLevel());
        return fold == null ? viewDistanceChunks : fold.limitViewDistance(viewDistanceChunks);
    }
}
