package com.exoticworlds.compat.biolith;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.exoticworlds.shape.flat.fold.TranslationLattice;
import com.exoticworlds.shape.flat.fold.WrapDomain;
import com.exoticworlds.shape.flat.noise.PeriodicNoiseSampler;

class ReplacementLapTest {
    private static final WrapDomain LAP_512 = new WrapDomain(-256, 256);

    private static final WrapDomain LAP_768 = new WrapDomain(-384, 384);

    private static final TranslationLattice CYLINDER = TranslationLattice.unskewed(LAP_512, new WrapDomain.Noop());

    private static final TranslationLattice SQUARE_TORUS = TranslationLattice.unskewed(LAP_512, LAP_512);

    private static final TranslationLattice UNEVEN_TORUS = TranslationLattice.unskewed(LAP_512, LAP_768);

    private static final TranslationLattice LATTICE_TORUS = new TranslationLattice(LAP_512, LAP_768, 64);

    private static final List<NamedLattice> LATTICES = List.of(new NamedLattice("cylinder", CYLINDER),
            new NamedLattice("square torus", SQUARE_TORUS), new NamedLattice("uneven torus", UNEVEN_TORUS),
            new NamedLattice("lattice torus", LATTICE_TORUS));

    private static final double[] SCALES = {1.0 / 2731.0, 1.0 / 683.0, 1.0 / 200.0, 1.0 / 171.0, 1.0 / 43.0, 1.0};

    private static final double SLACK = 1.0E-9;

    @Test
    void floorsAStarvedOctaveOnACylinderRingToTwoCellsAndShrinksTheOpenAxisAlike() {
        double scale = 1.0 / 2731.0;
        ReplacementLap lap = ReplacementLap.of(CYLINDER, scale);
        assertEquals(2L, lap.xPeriod());
        assertEquals(PeriodicNoiseSampler.UNBOUNDED_PERIOD, lap.zPeriod());
        assertEquals(LAP_512.domainLength / 2.0, 1.0 / (scale * lap.shrink()), SLACK);
    }

    @Test
    void roundsTheOtherLoopingAxisUpAtTheCommonShrink() {
        ReplacementLap lap = ReplacementLap.of(UNEVEN_TORUS, 1.0 / 200.0);
        assertEquals(3L, lap.xPeriod());
        assertEquals(5L, lap.zPeriod());
        assertEquals(3.0 / 2.56, lap.shrink(), SLACK);
    }

    @Test
    void leavesAnOctaveThatAlreadyClosesUnshrunk() {
        ReplacementLap lap = ReplacementLap.of(SQUARE_TORUS, 1.0);
        assertEquals(512L, lap.xPeriod());
        assertEquals(512L, lap.zPeriod());
        assertEquals(1.0, lap.shrink());
    }

    @Test
    void neverWidensACellOnAnyAxis() {
        for (NamedLattice named : LATTICES) {
            TranslationLattice lattice = named.lattice();
            for (double scale : SCALES) {
                ReplacementLap lap = ReplacementLap.of(lattice, scale);
                String at = " at scale " + scale + " in the " + named.name();
                assertTrue(lap.shrink() >= 1.0, () -> "the shrink widens cells" + at);
                assertPeriodClosesAtTheShrink(lattice.getX(), scale, lap.shrink(), lap.xPeriod(), at);
                assertPeriodClosesAtTheShrink(lattice.getZ(), scale, lap.shrink(), lap.zPeriod(), at);
            }
        }
    }

    private record NamedLattice(String name, TranslationLattice lattice) {
    }

    private static void assertPeriodClosesAtTheShrink(WrapDomain domain, double scale, double shrink, long period,
            String at) {
        if (!domain.isLooped()) {
            assertEquals(PeriodicNoiseSampler.UNBOUNDED_PERIOD, period, () -> "an open axis took a period" + at);
            return;
        }

        double cells = domain.domainLength * scale * shrink;
        assertTrue(period >= 2L, () -> "a looping axis closes under two cells" + at);
        assertTrue(period >= cells - SLACK, () -> "a looping axis rounds its cells down" + at);
        assertTrue(period < cells + 1.0 || period == 2L, () -> "a looping axis rounds past the next whole cell" + at);
    }
}
