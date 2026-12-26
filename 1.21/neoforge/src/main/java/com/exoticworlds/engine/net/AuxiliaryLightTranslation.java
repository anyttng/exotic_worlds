package com.exoticworlds.engine.net;

import java.util.HashMap;
import java.util.Map;

import com.exoticworlds.core.fold.DeckTransformation;

import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.payload.AuxiliaryLightDataPayload;

public final class AuxiliaryLightTranslation {
    public static void register() {
        PacketTranslator.registerClientboundChunkPayloadRewriter(AuxiliaryLightDataPayload.class,
                AuxiliaryLightTranslation::seated);
    }

    static CustomPacketPayload seated(AuxiliaryLightDataPayload payload, TranslationContext context) {
        DeckTransformation move = context.toClientMove(payload.pos(), ChunkTraffic.AUX_LIGHT);
        if (move.isIdentity()) {
            return payload;
        }

        Map<BlockPos, Byte> entries = new HashMap<>(payload.entries().size());
        payload.entries().forEach((pos, light) -> entries.put(move.apply(pos), light));
        return new AuxiliaryLightDataPayload(move.apply(payload.pos()), entries);
    }

    private AuxiliaryLightTranslation() {
    }
}
