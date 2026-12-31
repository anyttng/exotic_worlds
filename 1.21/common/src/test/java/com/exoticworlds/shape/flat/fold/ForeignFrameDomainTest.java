package com.exoticworlds.shape.flat.fold;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Random;

import org.junit.jupiter.api.Test;

import com.exoticworlds.core.ForeignSpan;

class ForeignFrameDomainTest {
    private static final long SEED = 0x5EEDL;
    private static final int SAMPLES = 2000;
    private static final int PLOT_MIN = 1_280_000;
    private static final int PLOT_MAX = 1_296_384;
    private static final int PLOT = PLOT_MIN + 64;

    private final ForeignFrameDomain domain = new ForeignFrameDomain(-32, 32, List.of(new ForeignSpan(PLOT_MIN, PLOT_MAX)));
    private final WrapDomain bare = new WrapDomain(-32, 32);

    @Test
    void aCoordinateInTheSpanIsNeitherOverNorFolded() {
        for (int coord : new int[] {PLOT_MIN, PLOT, PLOT_MAX - 1}) {
            assertTrue(ForeignFrameDomain.isForeign(domain, coord));
            assertTrue(ForeignFrameDomain.isForeign(domain, coord + 0.5));
            assertFalse(domain.isOver(coord));
            assertFalse(domain.isOver(coord + 0.5));
            assertEquals(coord, domain.fold(coord));
            assertEquals(coord + 0.5, domain.fold(coord + 0.5), 0.0);
            assertEquals(0, domain.overshoot(coord));
        }
    }

    @Test
    void theSpanIsHalfOpen() {
        assertFalse(ForeignFrameDomain.isForeign(domain, PLOT_MIN - 1));
        assertFalse(ForeignFrameDomain.isForeign(domain, PLOT_MAX));
        assertEquals(bare.fold(PLOT_MIN - 1), domain.fold(PLOT_MIN - 1));
        assertEquals(bare.fold(PLOT_MAX), domain.fold(PLOT_MAX));
        assertTrue(domain.isOver(PLOT_MAX));
    }

    @Test
    void aBareDomainKnowsNoForeignSpan() {
        assertFalse(ForeignFrameDomain.isForeign(bare, PLOT));
        assertEquals(bare.fold(PLOT), bare.lowerBound + Math.floorMod(PLOT - bare.lowerBound, bare.domainLength));
        assertTrue(bare.isOver(PLOT));
    }

    @Test
    void nearestCopyLeavesEitherForeignOperandWhereItIs() {
        assertEquals(PLOT, domain.nearestCopy(20, PLOT));
        assertEquals(20, domain.nearestCopy(PLOT, 20));
        assertEquals(PLOT + 0.5, domain.nearestCopy(20.0, PLOT + 0.5), 0.0);
        assertEquals(20.5, domain.nearestCopy(PLOT + 0.5, 20.5), 0.0);
        assertEquals(PLOT, domain.nearestCopy(20, PLOT));
        assertEquals(PLOT + 3, domain.nearestCopy(PLOT, PLOT + 3));
    }

    @Test
    void spanQuestionsReadAForeignStretchPlainly() {
        assertTrue(domain.isSpanInside(PLOT, PLOT + 3));

        assertFalse(domain.isOverlapping(0, 10, PLOT, PLOT + 10));
        assertTrue(domain.isOverlapping(PLOT, PLOT + 10, PLOT + 5, PLOT + 20));
        assertTrue(bare.isOverlapping(0, 10, PLOT, PLOT + 10));

        assertArrayEquals(new int[] {0, -1}, domain.laps(PLOT, PLOT + 10));
        assertArrayEquals(new int[] {0, 0}, domain.lapsBetween(PLOT, PLOT + 10, PLOT + 5, PLOT + 20));
        assertTrue(bare.laps(PLOT, PLOT + 10)[0] <= bare.laps(PLOT, PLOT + 10)[1]);

        List<double[]> spans = domain.spans(PLOT, PLOT + 100.5);
        assertEquals(1, spans.size());
        assertEquals(PLOT, spans.get(0)[0], 0.0);
        assertEquals(PLOT + 100.5, spans.get(0)[1], 0.0);

        List<int[]> cells = domain.cellSpans(PLOT, PLOT + 100);
        assertEquals(1, cells.size());
        assertEquals(PLOT, cells.get(0)[0]);
        assertEquals(PLOT + 100, cells.get(0)[1]);
    }

    @Test
    void everythingOutsideTheSpanFoldsAsBefore() {
        Random random = new Random(SEED);
        for (int i = 0; i < SAMPLES; i++) {
            int coord = sampleCoord(random, bare);
            int ref = sampleCoord(random, bare);
            assertEquals(bare.fold(coord), domain.fold(coord));
            assertEquals(bare.nearestCopy(ref, coord), domain.nearestCopy(ref, coord));
            assertEquals(bare.nearestCopy(ref + 0.25, coord + 0.75), domain.nearestCopy(ref + 0.25, coord + 0.75), 0.0);
            assertEquals(bare.isOver(coord), domain.isOver(coord));
            assertEquals(bare.overshoot(coord), domain.overshoot(coord));
        }

        assertEquals(bare.fold(-PLOT), domain.fold(-PLOT));
        assertTrue(domain.isOver(-PLOT));
        assertEquals(52, domain.nearestCopy(20, 52));
        assertEquals(-12, domain.nearestCopy(20, -12));
    }

    private static int sampleCoord(Random random, WrapDomain domain) {
        int reach = 3 * domain.domainLength;
        return domain.lowerBound - reach + random.nextInt(6 * domain.domainLength + 1);
    }
}
