package com.exoticworlds.engine.net;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ClientboundBlockEventPacket;
import net.minecraft.network.protocol.game.ClientboundBlockUpdatePacket;
import net.minecraft.network.protocol.game.ClientboundLevelEventPacket;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LevelEvent;

class ClientboundPacketRewritersTurnTest {
    private static final int EAST = 5;
    private static final int SOUTH = 3;
    private static final int WEST = 4;
    private static final int NORTH = 2;
    private static final int PISTON_EXTEND = 0;
    private static final int BLOCK_STATE_ID = 77;

    @Test
    void aBlockUpdateSentToAQuarterTurnSeatCarriesTheStateTurned() {
        ClientboundBlockUpdatePacket seated = ClientboundPacketRewriters.blockUpdate(
                new ClientboundBlockUpdatePacket(QuarterTurnSeat.SERVER_POS, QuarterTurnSeat.facing(Direction.NORTH)),
                QuarterTurnSeat.context());

        assertEquals(QuarterTurnSeat.SEAT_POS, seated.getPos());
        assertEquals(QuarterTurnSeat.facing(Direction.EAST), seated.getBlockState());
    }

    @Test
    void aPistonEventSentToAQuarterTurnSeatCarriesTheDirectionTurned() {
        ClientboundBlockEventPacket seated = ClientboundPacketRewriters.blockEvent(
                new ClientboundBlockEventPacket(QuarterTurnSeat.SERVER_POS, Blocks.PISTON, PISTON_EXTEND, EAST),
                QuarterTurnSeat.context());

        assertEquals(QuarterTurnSeat.SEAT_POS, seated.getPos());
        assertEquals(PISTON_EXTEND, seated.getB0());
        assertEquals(SOUTH, seated.getB1());
    }

    @Test
    void aCrafterEventSentToAQuarterTurnSeatCarriesTheDirectionTurned() {
        ClientboundLevelEventPacket seated = ClientboundPacketRewriters.levelEvent(
                new ClientboundLevelEventPacket(LevelEvent.PARTICLES_SHOOT_WHITE_SMOKE, QuarterTurnSeat.SERVER_POS, WEST, false),
                QuarterTurnSeat.context());

        assertEquals(QuarterTurnSeat.SEAT_POS, seated.getPos());
        assertEquals(NORTH, seated.getData());
    }

    @Test
    void aLevelEventWithoutADirectionKeepsItsData() {
        ClientboundLevelEventPacket seated = ClientboundPacketRewriters.levelEvent(
                new ClientboundLevelEventPacket(LevelEvent.PARTICLES_DESTROY_BLOCK, QuarterTurnSeat.SERVER_POS, BLOCK_STATE_ID, false),
                QuarterTurnSeat.context());

        assertEquals(QuarterTurnSeat.SEAT_POS, seated.getPos());
        assertEquals(BLOCK_STATE_ID, seated.getData());
    }
}
