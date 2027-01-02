package com.exoticworlds.engine.net;

import java.util.HashMap;
import java.util.Map;
import java.util.function.UnaryOperator;

import com.exoticworlds.core.fold.transform.DeckTransformation;

import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.level.ChunkPos;
import net.neoforged.neoforge.network.payload.AuxiliaryLightDataPayload;

public final class AuxiliaryLightTranslation {
    public static void register() {
        PacketTranslator.registerClientboundChunkPayloadRewriter(AuxiliaryLightDataPayload.class,
                AuxiliaryLightTranslation::seated);
    }

    static CustomPacketPayload seated(AuxiliaryLightDataPayload payload, TranslationContext context) {
        if (context.fold().isPreservingLocalIndices()) {
            ChunkPos clientChunk = context.toClient(payload.pos(), ChunkTraffic.AUX_LIGHT);
            return clientChunk.equals(payload.pos())
                    ? payload
                    : movedTo(payload, clientChunk, pos -> PositionSeats.movedToChunk(pos, clientChunk));
        }

        DeckTransformation move = context.toClientMove(payload.pos(), ChunkTraffic.AUX_LIGHT);
        if (move.isIdentity()) {
            return payload;
        }

        return movedTo(payload, move.apply(payload.pos()), move::apply);
    }

    private static AuxiliaryLightDataPayload movedTo(AuxiliaryLightDataPayload payload, ChunkPos clientChunk,
            UnaryOperator<BlockPos> toClient) {
        Map<BlockPos, Byte> entries = new HashMap<>(payload.entries().size());
        payload.entries().forEach((pos, light) -> entries.put(toClient.apply(pos), light));
        return new AuxiliaryLightDataPayload(clientChunk, entries);
    }

    private AuxiliaryLightTranslation() {
    }
}
