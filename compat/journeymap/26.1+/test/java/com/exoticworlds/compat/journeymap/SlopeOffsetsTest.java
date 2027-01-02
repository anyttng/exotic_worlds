package com.exoticworlds.compat.journeymap;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;

import org.junit.jupiter.api.Test;

import com.exoticworlds.core.fold.transform.FoldOrientation;

import net.minecraft.world.phys.Vec3;

class SlopeOffsetsTest {
    private static final int[][] NORTH_WEST_OFFSETS = {{0, -1}, {-1, -1}, {-1, 0}, {-2, -1}, {0, -2}};

    @Test
    void everyTurnedOffsetFoldsBackOntoItsCanonicalOffset() {
        for (FoldOrientation toCanonical : FoldOrientation.values()) {
            for (int[] canonical : NORTH_WEST_OFFSETS) {
                int[] client = SlopeOffsets.clientOffset(toCanonical, canonical[0], canonical[1]);
                Vec3 back = toCanonical.applyToDelta(new Vec3(client[0], 0.0, client[1]));

                assertArrayEquals(canonical, new int[] {(int) back.x, (int) back.z},
                        toCanonical + " did not carry the client offset back onto " + canonical[0] + "," + canonical[1]);
            }
        }
    }

    @Test
    void theNetsNorthLiesAlongTheClientsXOnAQuarterTurnedCopy() {
        assertArrayEquals(new int[] {-1, 0}, SlopeOffsets.clientOffset(FoldOrientation.QUARTER_TURN_CLOCKWISE, 0, -1),
                "a copy turned a quarter clockwise onto the net does not hold the net's north one block along -X");
    }
}
