package com.exoticworlds.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

import com.exoticworlds.accessors.ChunkPacketPosition;

import net.minecraft.network.protocol.game.ClientboundLightUpdatePacket;

@Mixin(ClientboundLightUpdatePacket.class)
public interface LightUpdatePacketAccessor extends ChunkPacketPosition {
    @Override
    @Mutable
    @Accessor("x")
    void exotic_worlds$setX(int x);

    @Override
    @Mutable
    @Accessor("z")
    void exotic_worlds$setZ(int z);
}
