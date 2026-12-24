package com.exoticworlds.compat.railways;

import com.exoticworlds.engine.net.PacketTranslator;
import com.railwayteam.railways.multiloader.fabric.PacketSetImpl.RailwaysPayload;
import com.railwayteam.railways.registry.CRPackets;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.ByteBufUtil;
import io.netty.buffer.Unpooled;

public final class RailwaysTranslation {
    public static void register() {
        if (!RailwaysMixinPlugin.RAILWAYS.isAdmitted()) {
            return;
        }

        PacketTranslator.registerServerboundPayloadRewriter(RailwaysPayload.class, (payload, context) -> {
            if (!payload.type().id().equals(CRPackets.PACKETS.c2sPacket)) {
                return payload;
            }

            ByteBuf packet = Unpooled.wrappedBuffer(payload.data());
            return withPacket(payload, packet, RailwaysPacketSet.toServer(packet, context));
        });
        PacketTranslator.registerClientboundChunkPayloadRewriter(RailwaysPayload.class, (payload, context) -> {
            if (!payload.type().id().equals(CRPackets.PACKETS.s2cPacket)) {
                return payload;
            }

            ByteBuf packet = Unpooled.wrappedBuffer(payload.data());
            return withPacket(payload, packet, RailwaysPacketSet.toClient(packet, context));
        });
    }

    private static RailwaysPayload withPacket(RailwaysPayload payload, ByteBuf packet, ByteBuf moved) {
        return moved == packet ? payload : new RailwaysPayload(payload.type(), ByteBufUtil.getBytes(moved));
    }

    private RailwaysTranslation() {
    }
}
