package com.exoticworlds.compat.railways;

import com.exoticworlds.engine.net.PacketTranslator;
import com.railwayteam.railways.multiloader.neoforge.CustomPayloadWrapper;
import com.railwayteam.railways.registry.CRPackets;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.FriendlyByteBuf;

public final class RailwaysTranslation {
    public static void register() {
        if (!RailwaysMixinPlugin.RAILWAYS.isAdmitted()) {
            return;
        }

        PacketTranslator.registerServerboundPayloadRewriter(CustomPayloadWrapper.class, (payload, context) ->
                payload.id().equals(CRPackets.PACKETS.c2sPacket)
                        ? withPacket(payload, RailwaysPacketSet.toServer(payload.data(), context))
                        : payload);
        PacketTranslator.registerClientboundChunkPayloadRewriter(CustomPayloadWrapper.class, (payload, context) ->
                payload.id().equals(CRPackets.PACKETS.s2cPacket)
                        ? withPacket(payload, RailwaysPacketSet.toClient(payload.data(), context))
                        : payload);
    }

    private static CustomPayloadWrapper withPacket(CustomPayloadWrapper payload, ByteBuf moved) {
        return moved == payload.data()
                ? payload
                : new CustomPayloadWrapper(payload.type(), new FriendlyByteBuf(moved));
    }

    private RailwaysTranslation() {
    }
}
