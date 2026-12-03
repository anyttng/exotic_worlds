package com.exoticworlds.engine.net;

import java.util.Map;
import java.util.function.BiFunction;

import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundAddTransientBlockPacket;

final class LinePacketRoutes {
    static final Map<Class<?>, BiFunction<Packet<?>, TranslationContext, Packet<?>>> CLIENTBOUND = Map.of(
            ClientboundAddTransientBlockPacket.class, PacketTranslator.rewriter(LinePacketRoutes::addTransientBlock));

    static ClientboundAddTransientBlockPacket addTransientBlock(ClientboundAddTransientBlockPacket packet, TranslationContext context) {
        BlockSeat seat = BlockSeat.of(context, packet.getPos());
        return new ClientboundAddTransientBlockPacket(
                seat.pos(), seat.orientation().applyToState(packet.getBlockState()));
    }

    private LinePacketRoutes() {
    }
}
