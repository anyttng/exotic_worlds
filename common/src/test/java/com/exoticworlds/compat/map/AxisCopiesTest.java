package com.exoticworlds.compat.map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.world.CoordinateConstants;

import net.minecraft.core.Direction;

class AxisCopiesTest {
    private static final int MIN = -512;
    private static final int WIDTH = 1024;

    @Test
    void aLoopedAxisNamesItsBounds() {
        AxisCopies axis = AxisCopies.looped(MIN, WIDTH);
        assertTrue(axis.isLooped(), "the looped axis reads as unbounded");
        assertEquals(MIN, axis.getMin(), "the first block moved");
        assertEquals(MIN + WIDTH, axis.getMax(), "the exclusive bound is not min + width");
        assertEquals(WIDTH, axis.getWidth(), "the width is not the extent");
    }

    @Test
    void clampViewKeepsTheViewInsideTheCanonicalCopy() {
        AxisCopies axis = AxisCopies.looped(MIN, WIDTH);
        assertEquals(100.5, axis.clampView(100.5, 200.0), "a view inside the world moved");
        assertEquals(MIN + 200.0, axis.clampView(MIN - 3000.0, 200.0), "a view past the first edge is not stopped 200 inside it");
        assertEquals(MIN + WIDTH - 200.0, axis.clampView(MIN + WIDTH + 3000.0, 200.0),
                "a view past the last edge is not stopped 200 inside it");
        assertEquals(0.0, axis.clampView(300.0, 600.0), "a view wider than the world is not centered on it at 0");
        assertEquals(-5000.0, AxisCopies.UNBOUNDED.clampView(-5000.0, 200.0), "an unbounded axis clamped a view");
    }

    @Test
    void anUnboundedAxisHasNoExtent() {
        AxisCopies axis = AxisCopies.UNBOUNDED;
        assertFalse(axis.isLooped(), "the unbounded axis reads as looped");
        assertEquals(0, axis.getWidth(), "an unbounded axis has a width");
    }

    @Test
    void aLoopedAxisClipsASpanToTheWorld() {
        AxisCopies axis = AxisCopies.looped(MIN, WIDTH);
        assertEquals(MIN, axis.clipMin(MIN - 100), "a span starting before the world was not clipped to min");
        assertEquals(MIN + 100, axis.clipMin(MIN + 100), "a span starting inside the world was moved");
        assertEquals(MIN + WIDTH, axis.clipMax(MIN + WIDTH + 100), "a span ending past the world was not clipped to max");
        assertEquals(MIN + WIDTH - 100, axis.clipMax(MIN + WIDTH - 100), "a span ending inside the world was moved");
    }

    @Test
    void anUnboundedAxisClipsNothing() {
        AxisCopies axis = AxisCopies.UNBOUNDED;
        assertEquals(-40000000, axis.clipMin(-40000000), "an unbounded axis clipped a span start");
        assertEquals(40000000, axis.clipMax(40000000), "an unbounded axis clipped a span end");
    }

    @Test
    void anUnboundedAxisHasNoBounds() {
        AxisCopies axis = AxisCopies.UNBOUNDED;
        assertThrows(IllegalStateException.class, axis::getMin, "min answered on an unbounded axis");
        assertThrows(IllegalStateException.class, axis::getMax, "max answered on an unbounded axis");
    }

    @Test
    void aCuboidLoopsNeitherAxis() {
        WorldFold cuboid = MapFolds.cuboid(2, 3, 2);
        for (Direction.Axis axis : CoordinateConstants.HORIZONTAL_AXES) {
            assertSame(AxisCopies.UNBOUNDED, AxisCopies.of(cuboid, axis), "a cuboid's " + axis + " reads as looped");
            assertSame(AxisCopies.UNBOUNDED, AxisCopies.ofChunks(cuboid, axis),
                    "a cuboid's " + axis + " reads as looped in chunks");
        }
    }

    @Test
    void aLoopedAxisNeedsAWidth() {
        assertThrows(IllegalArgumentException.class, () -> AxisCopies.looped(MIN, 0), "a zero width was accepted");
    }

    @Test
    void withinOneLapStopsTheCoordinateAWorldShortOfLappingTheAnchor() {
        AxisCopies axis = AxisCopies.looped(MIN, WIDTH);
        assertEquals(100, axis.withinOneLap(0, 100), "a coordinate inside one lap moved");
        assertEquals(WIDTH - 1, axis.withinOneLap(0, WIDTH - 1), "the last coordinate of the lap moved");
        assertEquals(WIDTH - 1, axis.withinOneLap(0, 3000), "a coordinate past the lap is not stopped at width - 1");
        assertEquals(-(WIDTH - 1), axis.withinOneLap(0, -3000), "a coordinate a lap back is not stopped at -(width - 1)");
        assertEquals(5000, AxisCopies.UNBOUNDED.withinOneLap(0, 5000), "an unbounded axis has laps");
    }
}
