package com.exoticworlds.engine.net;

import io.netty.buffer.ByteBuf;

import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

final class ChunkKeyCodec {
    static final StreamCodec<ByteBuf, Long> STREAM_CODEC = ByteBufCodecs.VAR_LONG;

    private ChunkKeyCodec() {
    }
}
