package com.exoticworlds.engine.net;

import java.util.Map;
import java.util.function.BiFunction;

import com.exoticworlds.core.fold.transform.FoldOrientation;

import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundAddEntityMotionPacket;
import net.minecraft.network.protocol.game.ClientboundAddTransientBlockPacket;

final class LinePacketRoutes {
    static final Map<Class<?>, BiFunction<Packet<?>, TranslationContext, Packet<?>>> CLIENTBOUND = Map.of(
            ClientboundAddTransientBlockPacket.class, PacketTranslator.rewriter(LinePacketRoutes::addTransientBlock),
            ClientboundAddEntityMotionPacket.class, PacketTranslator.rewriter(LinePacketRoutes::addEntityMotion));

    static ClientboundAddTransientBlockPacket addTransientBlock(ClientboundAddTransientBlockPacket packet, TranslationContext context) {
        BlockSeat seat = BlockSeat.of(context, packet.getPos());
        return new ClientboundAddTransientBlockPacket(
                seat.pos(), seat.orientation().applyToState(packet.getBlockState()));
    }

    static Packet<?> addEntityMotion(ClientboundAddEntityMotionPacket packet, TranslationContext context) {
        FoldOrientation orientation = EntitySeat.orientationOf(context, packet.id());
        return orientation.isIdentity()
                ? packet
                : new ClientboundAddEntityMotionPacket(packet.id(), orientation.applyToDelta(packet.impulse()));
    }

    private LinePacketRoutes() {
    }
}
