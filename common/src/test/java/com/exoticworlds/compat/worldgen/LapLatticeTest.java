package com.exoticworlds.compat.worldgen;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;

import org.junit.jupiter.api.Test;

import com.exoticworlds.compat.map.MapFolds;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.shape.flat.fold.PeriodicFold;
import com.exoticworlds.shape.flat.fold.TranslationLattice;

class LapLatticeTest {
    @Test
    void aTorusAnswersItsOwnLattice() {
        WorldFold torus = MapFolds.torus(-4, 4);
        assertSame(PeriodicFold.require(torus).getBlockLattice(), LapLattice.ofBlocks(torus));
    }

    @Test
    void aCuboidAnswersALatticeOpenOnBothAxes() {
        TranslationLattice lattice = LapLattice.ofBlocks(MapFolds.cuboid(2, 3, 2));
        assertFalse(lattice.getX().isLooped());
        assertFalse(lattice.getZ().isLooped());
        assertFalse(lattice.isSkewed());
    }
}
