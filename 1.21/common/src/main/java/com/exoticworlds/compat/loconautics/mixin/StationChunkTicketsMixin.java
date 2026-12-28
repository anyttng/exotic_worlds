package com.exoticworlds.compat.loconautics.mixin;

import java.util.List;
import java.util.Set;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.fold.WorldLoopAttachments;
import com.exoticworlds.engine.fold.NearestCopy;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.lycoris.loconautics.trainphysics.SableTrain;
import com.lycoris.loconautics.trainphysics.state.StationChunkTickets;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;

@Mixin(value = StationChunkTickets.class, remap = false)
public abstract class StationChunkTicketsMixin {
    @Inject(method = "holdConsist",
            at = @At(value = "FIELD",
                    target = "Lcom/lycoris/loconautics/config/LoconauticsConfig;KEEP_COUPLED_TRAINS_LOADED:"
                            + "Lnet/neoforged/neoforge/common/ModConfigSpec$BooleanValue;"))
    private static void exotic_worlds$nameChunksOnce(SableTrain train, CallbackInfo ci,
            @Local Set<ChunkPos> chunks) {
        WorldFold fold = WorldLoopAttachments.getWrappedFold(train.level());
        if (fold == null) {
            return;
        }

        List<ChunkPos> physical = chunks.stream().map(fold::fold).toList();
        chunks.clear();
        chunks.addAll(physical);
    }

    @WrapOperation(method = "playerNear",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/world/level/ChunkPos;getChessboardDistance"
                            + "(Lnet/minecraft/world/level/ChunkPos;)I"))
    private static int exotic_worlds$distanceAcrossSeam(ChunkPos player, ChunkPos chunk, Operation<Integer> original,
            @Local(argsOnly = true) ServerLevel level) {
        return original.call(player, NearestCopy.toward(WorldLoopAttachments.getWrappedFold(level), player, chunk));
    }
}
