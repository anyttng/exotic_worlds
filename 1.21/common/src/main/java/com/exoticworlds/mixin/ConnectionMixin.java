package com.exoticworlds.mixin;

import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import com.exoticworlds.engine.net.EmptiedPackets;
import com.exoticworlds.engine.net.PacketTranslator;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;

import io.netty.channel.Channel;
import net.minecraft.network.Connection;
import net.minecraft.network.PacketListener;
import net.minecraft.network.PacketSendListener;
import net.minecraft.network.protocol.Packet;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;

@Mixin(Connection.class)
public class ConnectionMixin {
    @Shadow
    private Channel channel;

    @Shadow
    public @Nullable PacketListener getPacketListener() {
        throw new AssertionError();
    }

    @Shadow
    public void flushChannel() {
        throw new AssertionError();
    }

    @WrapMethod(method = "sendPacket(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketSendListener;Z)V")
    private void exotic_worlds$translateOutgoing(Packet<?> packet, @Nullable PacketSendListener listener, boolean flush,
            Operation<Void> original) {
        ServerPlayer player = exotic_worlds$playerOf(this.getPacketListener());
        if (player == null) {
            original.call(packet, listener, flush);
            return;
        }

        Packet<?> translated = PacketTranslator.toClient(packet, player);
        if (EmptiedPackets.isEmptied(packet, translated)) {
            exotic_worlds$completeUnsent(listener, flush);
            return;
        }

        original.call(translated, listener, flush);
    }

    @Unique
    private void exotic_worlds$completeUnsent(@Nullable PacketSendListener listener, boolean flush) {
        if (flush) {
            this.flushChannel();
        }

        if (listener != null) {
            this.channel.newSucceededFuture().addListener(future -> listener.onSuccess());
        }
    }

    @ModifyVariable(method = "channelRead0", at = @At("HEAD"), argsOnly = true)
    private Packet<?> exotic_worlds$translateIncoming(Packet<?> packet) {
        ServerPlayer player = exotic_worlds$playerOf(this.getPacketListener());
        return player == null ? packet : PacketTranslator.toServer(packet, player);
    }

    @Unique
    private static @Nullable ServerPlayer exotic_worlds$playerOf(@Nullable PacketListener listener) {
        return listener instanceof ServerGamePacketListenerImpl gameListener ? gameListener.player : null;
    }
}
