package com.exoticworlds.engine.net;

import com.exoticworlds.ExoticWorlds;
import com.exoticworlds.core.fold.FoldOrientation;

import io.netty.buffer.ByteBuf;

import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record ChunkSeatPayload(long clientChunk, long canonicalChunk, FoldOrientation toCanonical)
        implements CustomPacketPayload {
    private static final String PAYLOAD_ID = "chunk_seat";

    public static final Type<ChunkSeatPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(ExoticWorlds.MODID, PAYLOAD_ID));

    private static final int SWAPPING_AXES_BIT = 1;
    private static final int X_FLIPPED_BIT = 2;
    private static final int Z_FLIPPED_BIT = 4;

    private static final StreamCodec<ByteBuf, FoldOrientation> ORIENTATION_CODEC = ByteBufCodecs.BYTE.map(
            ChunkSeatPayload::orientationOf, ChunkSeatPayload::bitsOf);

    public static final StreamCodec<ByteBuf, ChunkSeatPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_LONG, ChunkSeatPayload::clientChunk,
            ByteBufCodecs.VAR_LONG, ChunkSeatPayload::canonicalChunk,
            ORIENTATION_CODEC, ChunkSeatPayload::toCanonical,
            ChunkSeatPayload::new);

    @Override
    public Type<ChunkSeatPayload> type() {
        return TYPE;
    }

    private static FoldOrientation orientationOf(byte bits) {
        return FoldOrientation.of((bits & SWAPPING_AXES_BIT) != 0, (bits & X_FLIPPED_BIT) != 0,
                (bits & Z_FLIPPED_BIT) != 0);
    }

    private static byte bitsOf(FoldOrientation orientation) {
        return (byte) ((orientation.isSwappingAxes() ? SWAPPING_AXES_BIT : 0)
                | (orientation.isXFlipped() ? X_FLIPPED_BIT : 0)
                | (orientation.isZFlipped() ? Z_FLIPPED_BIT : 0));
    }
}
