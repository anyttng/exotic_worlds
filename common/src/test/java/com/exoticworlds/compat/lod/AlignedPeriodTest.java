package com.exoticworlds.compat.lod;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import com.exoticworlds.compat.map.MapFolds;
import com.exoticworlds.core.fold.WorldFold;

import net.minecraft.core.Direction;

class AlignedPeriodTest {
    private static final int ALIGN_EXPONENT = 6;

    @Test
    void aCuboidHasNoPeriodAndMovesNoCoordinate() {
        WorldFold cuboid = MapFolds.cuboid(2, 3, 2);
        AlignedPeriod period = AlignedPeriod.of(cuboid, 0, ALIGN_EXPONENT);
        assertEquals(new AlignedPeriod(0L, 0L, 0L), period);
        assertEquals(-5000L, period.foldX(cuboid, -5000L, 7000L));
        assertEquals(7000L, period.foldZ(cuboid, 7000L));
        assertEquals(1, period.laps(cuboid, Direction.Axis.X));
        assertEquals(1, period.laps(cuboid, Direction.Axis.Z));
    }
}
