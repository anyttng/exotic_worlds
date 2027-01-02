package com.exoticworlds.engine.net;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import com.exoticworlds.core.fold.transform.FoldOrientation;

import net.minecraft.world.level.block.LevelEvent;

class DirectionalLevelEventsTest {
    private static final FoldOrientation CLOCKWISE = FoldOrientation.QUARTER_TURN_CLOCKWISE;

    private static final int UP = 1;
    private static final int NORTH = 2;
    private static final int WEST = 4;

    @Test
    void theBrushEventsCarryTheirDirectionTurned() {
        for (int type : new int[] {LevelEvent.PARTICLES_DESTROY_PROGRESS, LevelEvent.PARTICLES_AND_SOUND_DESTROY_PROGRESS}) {
            assertEquals(NORTH, EventDirections.turnedLevelEventData(type, WEST, CLOCKWISE), "event " + type);
            assertEquals(UP, EventDirections.turnedLevelEventData(type, UP, CLOCKWISE), "event " + type);
        }
    }
}
