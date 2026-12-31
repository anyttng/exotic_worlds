package com.exoticworlds.compat.wover;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.exoticworlds.shape.flat.model.ShapeFixtures;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.fold.WorldFolds;
import com.exoticworlds.engine.noise.ClimateScaleCompression;

class LapMapStackTest {
    private static final int LOWER_VERTICAL = 0;

    private static final int UPPER_VERTICAL = 1;

    private static final int PALETTE = 6;

    private static final float SCALE = 32.0F;

    private static final LapPicker<Integer> PICKER = new LapPicker<>(
            random -> random.nextInt(PALETTE), (biome, random) -> biome);

    private static boolean isVertical(int biome) {
        return biome == LOWER_VERTICAL || biome == UPPER_VERTICAL;
    }

    @Test
    void everyLayerReadsTheLowestVerticalPickAtAPointAndItsOwnPickElsewhere() {
        WorldFold fold = WorldFolds.of(ShapeFixtures.torus(ShapeFixtures.loopedBounds(-64, 64, -64, 64)));
        HexLapMap<Integer> lower = new HexLapMap<>(fold, SCALE, ClimateScaleCompression.NO_COMPRESSION, 1, PICKER);
        HexLapMap<Integer> upper = new HexLapMap<>(fold, SCALE, ClimateScaleCompression.NO_COMPRESSION, 2, PICKER);
        new LapMapStack<>(fold, List.of(lower, upper), LapMapStackTest::isVertical);
        int vertical = 0;
        int bothVertical = 0;
        for (int x = -1024; x < 1024; x += 13) {
            for (int z = -1024; z < 1024; z += 17) {
                int lowerPick = lower.pickAt(x, z);
                int upperPick = upper.pickAt(x, z);
                String where = "x " + x + " z " + z;
                if (isVertical(lowerPick)) {
                    vertical++;
                    bothVertical += isVertical(upperPick) ? 1 : 0;
                    assertEquals(lowerPick, lower.biomeAt(x, z), where + ", the lower layer's own vertical pick");
                    assertEquals(lowerPick, upper.biomeAt(x, z), where + ", the lower layer's vertical pick");
                } else if (isVertical(upperPick)) {
                    vertical++;
                    assertEquals(upperPick, lower.biomeAt(x, z), where + ", the upper layer's vertical pick");
                    assertEquals(upperPick, upper.biomeAt(x, z), where + ", the upper layer's own vertical pick");
                } else {
                    assertEquals(lowerPick, lower.biomeAt(x, z), where + ", the lower layer's own pick");
                    assertEquals(upperPick, upper.biomeAt(x, z), where + ", the upper layer's own pick");
                }
            }
        }

        assertTrue(vertical > 0, "no layer picked a vertical biome");
        assertTrue(bothVertical > 0, "no point held a vertical pick on both layers");
    }
}
