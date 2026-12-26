package com.exoticworlds.mixin;

import java.util.Map;
import java.util.Set;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.exoticworlds.engine.client.HeldChunkSeats;
import com.exoticworlds.engine.client.SyncedTagFold;
import com.exoticworlds.engine.level.PublishedShapes;
import com.exoticworlds.engine.net.ComponentPositions;

import net.minecraft.client.multiplayer.ClientPacketListener;

@Mixin(ClientPacketListener.class)
public class ClientPacketListenerMixin {
    @Inject(method = "clearLevel", at = @At("RETURN"))
    private void exotic_worlds$forgetWhatTheServerPublished(CallbackInfo ci) {
        PublishedShapes.clear();
        HeldChunkSeats.client().clear();
        SyncedTagFold.declare(Map.of());
        ComponentPositions.declare(Set.of());
    }
}
