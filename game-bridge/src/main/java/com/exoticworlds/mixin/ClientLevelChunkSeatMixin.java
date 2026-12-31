package com.exoticworlds.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.exoticworlds.core.world.ChunkPositions;
import com.exoticworlds.engine.client.HeldChunkSeats;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.level.chunk.LevelChunk;

@Mixin(ClientLevel.class)
public class ClientLevelChunkSeatMixin {
    @Inject(method = "unload", at = @At("HEAD"))
    private void exotic_worlds$forgetChunkSeat(LevelChunk chunk, CallbackInfo ci) {
        HeldChunkSeats.client().forget(this, ChunkPositions.pack(chunk.getPos()));
    }
}
