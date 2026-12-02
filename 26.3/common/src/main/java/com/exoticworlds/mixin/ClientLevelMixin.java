package com.exoticworlds.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.exoticworlds.accessors.ClientBoundsHolder;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.fold.WorldFolds;
import com.exoticworlds.core.fold.WorldLoopAttachments;
import com.exoticworlds.engine.client.HeldChunkSeats;
import com.exoticworlds.engine.noise.GenerationFoldContext;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.chunk.LevelChunk;

@Mixin(ClientLevel.class)
public class ClientLevelMixin implements ClientBoundsHolder {
    @Unique
    private WorldFold exotic_worlds$clientBounds = WorldFolds.NOOP;

    @Override
    public WorldFold exotic_worlds$getClientBounds() {
        return this.exotic_worlds$clientBounds;
    }

    @Override
    public void exotic_worlds$setClientBounds(WorldFold fold) {
        this.exotic_worlds$clientBounds = fold;
    }

    @Inject(method = "unload", at = @At("HEAD"))
    private void exotic_worlds$forgetChunkSeat(LevelChunk chunk, CallbackInfo ci) {
        HeldChunkSeats.client().forget(this, chunk.getPos().pack());
    }

    @WrapMethod(method = "getPrecipitationAt")
    private Biome.Precipitation exotic_worlds$bindPrecipitationFold(
            BlockPos pos, Operation<Biome.Precipitation> original) {
        WorldFold fold = WorldLoopAttachments.getNoiseFold((Level) (Object) this);
        try (GenerationFoldContext.Context.FoldScope _ = GenerationFoldContext.getContext().withFold(fold)) {
            return original.call(pos);
        }
    }
}
