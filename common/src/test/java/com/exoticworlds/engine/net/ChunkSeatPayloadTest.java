package com.exoticworlds.engine.net;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import com.exoticworlds.core.fold.transform.FoldOrientation;
import com.exoticworlds.core.world.ChunkPositions;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;


class ChunkSeatPayloadTest {
    @Test
    void everyTurnSurvivesTheWire() {
        for (FoldOrientation orientation : FoldOrientation.values()) {
            ChunkSeatPayload sent = new ChunkSeatPayload(ChunkPositions.pack(-3, 17), ChunkPositions.pack(40, -2),
                    orientation);
            ByteBuf buffer = Unpooled.buffer();
            ChunkSeatPayload.STREAM_CODEC.encode(buffer, sent);

            assertEquals(sent, ChunkSeatPayload.STREAM_CODEC.decode(buffer), orientation + " came back changed");
        }
    }
}
