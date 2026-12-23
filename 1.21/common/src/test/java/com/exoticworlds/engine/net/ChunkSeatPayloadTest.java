package com.exoticworlds.engine.net;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import com.exoticworlds.core.fold.FoldOrientation;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

import net.minecraft.world.level.ChunkPos;

class ChunkSeatPayloadTest {
    @Test
    void everyTurnSurvivesTheWire() {
        for (FoldOrientation orientation : FoldOrientation.values()) {
            ChunkSeatPayload sent = new ChunkSeatPayload(new ChunkPos(-3, 17).toLong(), new ChunkPos(40, -2).toLong(),
                    orientation);
            ByteBuf buffer = Unpooled.buffer();
            ChunkSeatPayload.STREAM_CODEC.encode(buffer, sent);

            assertEquals(sent, ChunkSeatPayload.STREAM_CODEC.decode(buffer), orientation + " came back changed");
        }
    }
}
