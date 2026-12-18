package com.exoticworlds.compat.map;

import static org.junit.jupiter.api.Assertions.assertSame;

import org.junit.jupiter.api.Test;

import com.exoticworlds.core.fold.WorldFold;

class MapCopiesTest {
    private static final WorldFold TORUS = MapFolds.torus(-16, 16);
    private static final WorldFold CUBOID = MapFolds.cuboid(2, 3, 2);

    @Test
    void aCuboidReadsBothSettingsAsRepeated() {
        assertSame(MapCopies.REPEATED, MapCopies.SINGLE.on(CUBOID), "one copy of the net hid its outline");
        assertSame(MapCopies.REPEATED, MapCopies.REPEATED.on(CUBOID), "the repeated setting changed on a cuboid");
    }

    @Test
    void aWorldWithCopiesKeepsTheSetting() {
        assertSame(MapCopies.SINGLE, MapCopies.SINGLE.on(TORUS), "a torus lost its single copy");
        assertSame(MapCopies.REPEATED, MapCopies.REPEATED.on(TORUS), "a torus lost its repeated copies");
        assertSame(MapCopies.SINGLE, MapCopies.SINGLE.on(null), "an unshaped world lost the setting");
    }
}
