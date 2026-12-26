package com.exoticworlds.compat.railways;

import java.util.function.Supplier;

import com.exoticworlds.compat.railways.mixin.PacketSetAccessor;
import com.exoticworlds.engine.net.TranslationContext;
import com.google.common.base.Suppliers;
import com.railwayteam.railways.registry.CRPackets;

import io.netty.buffer.ByteBuf;

final class RailwaysPacketSet {
    private static final Supplier<PacketBodyMoves> TO_SERVER = Suppliers.memoize(() -> new PacketBodyMoves(
            RailwaysPacketRows.TO_SERVER, ((PacketSetAccessor) CRPackets.PACKETS).exotic_worlds$getC2sTypes()));
    private static final Supplier<PacketBodyMoves> TO_CLIENT = Suppliers.memoize(() -> new PacketBodyMoves(
            RailwaysPacketRows.TO_CLIENT, ((PacketSetAccessor) CRPackets.PACKETS).exotic_worlds$getS2cTypes()));

    static ByteBuf toServer(ByteBuf packet, TranslationContext context) {
        return TO_SERVER.get().apply(packet, context);
    }

    static ByteBuf toClient(ByteBuf packet, TranslationContext context) {
        return TO_CLIENT.get().apply(packet, context);
    }

    private RailwaysPacketSet() {
    }
}
