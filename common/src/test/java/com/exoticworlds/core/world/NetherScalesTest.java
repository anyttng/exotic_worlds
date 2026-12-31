package com.exoticworlds.core.world;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;

import org.junit.jupiter.api.Test;

class NetherScalesTest {
    private static final List<Integer> ALLOWED = List.of(1, 2, 4, 8);
    private static final List<Integer> ALLOWED_WITHOUT_DEFAULT = List.of(1, 3);

    @Test
    void anAllowedScaleNormalizesToItself() {
        for (int scale : ALLOWED) {
            assertEquals(scale, NetherScales.normalize(scale, ALLOWED));
        }
    }

    @Test
    void aDisallowedScaleFallsToTheLargestAllowedBelowIt() {
        assertEquals(2, NetherScales.normalize(3, ALLOWED));
        assertEquals(8, NetherScales.normalize(300, ALLOWED));
        assertEquals(3, NetherScales.normalize(NetherScales.DEFAULT, ALLOWED_WITHOUT_DEFAULT));
    }

    @Test
    void aScaleUnderEveryAllowedOneTakesTheSmallest() {
        assertEquals(1, NetherScales.normalize(0, ALLOWED));
    }
}
