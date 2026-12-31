package com.exoticworlds.shape.flat.noise;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import com.exoticworlds.shape.flat.model.FlatShape;
import com.exoticworlds.shape.flat.model.ShapeFixtures;
import com.exoticworlds.core.option.ShapeOptions;
import com.exoticworlds.shape.flat.model.WorldLoopBounds;
import com.exoticworlds.shape.flat.fold.DeckGroupFold;
import com.exoticworlds.shape.flat.fold.PeriodicFold;
import com.exoticworlds.shape.flat.fold.PeriodicFolds;
import com.exoticworlds.shape.flat.fold.TranslationLattice;
import com.exoticworlds.shape.flat.fold.WrapDomain;

class DomainWarpTest {
    private static final int WIDTH_CHUNKS = 32;

    private static final double XZ_SCALE = 0.25;

    private static final double SHIFT_BLOCKS = 3.0;

    private static final int BLOCK = 137;

    private static final double[] FACTORS = {1.0, 2.0, 6.24};

    private static final PeriodicFold FOLD =
            PeriodicFolds.of(ShapeFixtures.torus(WorldLoopBounds.ofWidth(WIDTH_CHUNKS)));

    private static final TranslationLattice LATTICE = FOLD.getBlockLattice();

    private static final WrapDomain DOMAIN = LATTICE.getX();

    private static final PeriodicFold SKEWED = new DeckGroupFold(
            FlatShape.latticeTorus(WorldLoopBounds.ofWidth(WIDTH_CHUNKS), 7), ShapeOptions.DEFAULT);

    @Test
    void warpDisplacementIsTheSameCellCountAtEveryCompressionFactor() {
        for (double factor : FACTORS) {
            double scale = XZ_SCALE * factor;
            long period = PeriodicNoiseSampler.period(DOMAIN, scale, LapFloor.of(FOLD));

            assertEquals(SHIFT_BLOCKS, cells(SHIFT_BLOCKS, scale, period) - cells(0.0, scale, period), SHIFT_BLOCKS / period,
                    "compression factor " + factor);
        }
    }

    @Test
    void theWarpedCoordinateStillClosesOnALap() {
        for (double factor : FACTORS) {
            double scale = XZ_SCALE * factor;

            assertEquals(DomainWarp.applyX(LATTICE, BLOCK, BLOCK, SHIFT_BLOCKS, scale),
                    DomainWarp.applyX(LATTICE, BLOCK + DOMAIN.domainLength, BLOCK, SHIFT_BLOCKS, scale),
                    "compression factor " + factor);
        }
    }

    @Test
    void theWarpedCoordinateClosesOnBothSkewedDeckGenerators() {
        TranslationLattice skewed = SKEWED.getBlockLattice();
        int widthBlocks = skewed.getX().domainLength;
        int heightBlocks = skewed.getZ().domainLength;
        for (double factor : FACTORS) {
            double scale = XZ_SCALE * factor;
            double x = DomainWarp.applyX(skewed, BLOCK, BLOCK, SHIFT_BLOCKS, scale);
            double z = DomainWarp.applyZ(skewed, BLOCK, SHIFT_BLOCKS, scale);

            assertEquals(x, DomainWarp.applyX(skewed, BLOCK + widthBlocks, BLOCK, SHIFT_BLOCKS, scale));
            assertEquals(x, DomainWarp.applyX(skewed, BLOCK + skewed.getSkew(), BLOCK + heightBlocks, SHIFT_BLOCKS, scale));
            assertEquals(z, DomainWarp.applyZ(skewed, BLOCK + heightBlocks, SHIFT_BLOCKS, scale));
        }
    }

    private static double cells(double shiftBlocks, double scale, long period) {
        return PeriodicNoiseSampler.foldAndScale(DOMAIN, period, scale,
                DomainWarp.applyX(LATTICE, BLOCK, BLOCK, shiftBlocks, scale));
    }
}
