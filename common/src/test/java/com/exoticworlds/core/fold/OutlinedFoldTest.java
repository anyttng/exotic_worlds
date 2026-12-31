package com.exoticworlds.core.fold;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

import com.exoticworlds.shape.cuboid.fold.CuboidAtlas;
import com.exoticworlds.shape.cuboid.fold.CuboidFixtures;
import com.exoticworlds.shape.flat.model.ShapeFixtures;

class OutlinedFoldTest {
    @Test
    void aCuboidHandsOverTheOutlineOfItsNet() {
        CuboidAtlas atlas = CuboidAtlas.of(2, 3, 2, 0, 0);
        assertEquals(atlas.outline(), OutlinedFold.of(CuboidFixtures.cuboidFold(atlas)).getOutline());
    }

    @Test
    void aFoldWithAPeriodHasNoOutline() {
        assertNull(OutlinedFold.of(WorldFolds.of(ShapeFixtures.torus(ShapeFixtures.loopedBounds(-16, 16, -16, 16)))));
        assertNull(OutlinedFold.of(WorldFolds.NOOP));
        assertNull(OutlinedFold.of(null));
    }
}
