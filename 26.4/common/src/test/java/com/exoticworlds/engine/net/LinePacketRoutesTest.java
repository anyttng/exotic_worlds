package com.exoticworlds.engine.net;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ClientboundAddTransientBlockPacket;

class LinePacketRoutesTest {
    @Test
    void aTransientBlockSentToAQuarterTurnSeatCarriesTheStateTurned() {
        ClientboundAddTransientBlockPacket seated = LinePacketRoutes.addTransientBlock(
                new ClientboundAddTransientBlockPacket(QuarterTurnSeat.SERVER_POS, QuarterTurnSeat.facing(Direction.WEST)),
                QuarterTurnSeat.context());

        assertEquals(QuarterTurnSeat.SEAT_POS, seated.getPos());
        assertEquals(QuarterTurnSeat.facing(Direction.NORTH), seated.getBlockState());
    }
}
