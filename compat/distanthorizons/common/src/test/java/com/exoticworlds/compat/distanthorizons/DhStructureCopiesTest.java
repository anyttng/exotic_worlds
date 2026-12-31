package com.exoticworlds.compat.distanthorizons;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import com.exoticworlds.compat.map.WorldCopies.Copy;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.shape.flat.model.ShapeFixtures;
import com.exoticworlds.shape.flat.fold.PeriodicFold;
import com.exoticworlds.shape.flat.fold.PeriodicFolds;

import net.minecraft.core.Direction;

class DhStructureCopiesTest {
    private static final int WINDOW = 64;
    private static final int REACH = 128;
    private static final Copy HERE = new Copy(0, 0);
    private static final PeriodicFold TORUS = PeriodicFolds.of(ShapeFixtures.torus(128));

    @Test
    void aWindowInlandAsksTheWorldOnce() {
        assertEquals(Set.of(HERE), copies(TORUS, 0, 0));
    }

    @Test
    void aWorldWithoutAFoldIsAskedOnce() {
        assertEquals(Set.of(HERE), copies(null, 1024, 1024));
    }

    @Test
    void aWindowAtAnEdgeAsksTheWorldALapAway() {
        assertEquals(Set.of(HERE, new Copy(-2048, 0)), copies(TORUS, -1024, 0));
        assertEquals(Set.of(HERE, new Copy(2048, 0)), copies(TORUS, 1024 - WINDOW, 0));
    }

    @Test
    void theReachOfAStartEndsTheEdge() {
        assertEquals(Set.of(HERE, new Copy(2048, 0)), copies(TORUS, 1024 - WINDOW - REACH + 16, 0));
        assertEquals(Set.of(HERE), copies(TORUS, 1024 - WINDOW - REACH, 0));
    }

    @Test
    void aWindowInACornerAsksFourCopies() {
        assertEquals(Set.of(HERE, new Copy(-2048, 0), new Copy(0, -2048), new Copy(-2048, -2048)),
                copies(TORUS, -1024, -1024));
    }

    @Test
    void aWindowPastTheEdgeAsksTheCopyItLiesIn() {
        assertEquals(Set.of(new Copy(2048, 0)), copies(TORUS, 2048, 0));
    }

    @Test
    void aSkewedLapMovesBothAxes() {
        PeriodicFold skewed = PeriodicFolds.of(ShapeFixtures.latticeTorus(128, 128, 32));

        assertEquals(Set.of(HERE, new Copy(512, 2048)), copies(skewed, 0, 1024 - WINDOW));
    }

    @Test
    void aCylinderHasNoCopyAlongItsOpenAxis() {
        PeriodicFold cylinder = PeriodicFolds.of(ShapeFixtures.cylinder(Direction.Axis.X, 128));

        assertEquals(Set.of(HERE), copies(cylinder, 0, 1024 - WINDOW));
        assertEquals(Set.of(HERE, new Copy(2048, 0)), copies(cylinder, 1024 - WINDOW, 5000));
    }

    @Test
    void aWideWorldOffTheSectionGridStillAsksTwoCopiesAtAnEdge() {
        PeriodicFold wide = PeriodicFolds.of(ShapeFixtures.torus(1875));
        int min = wide.getMinBlock(Direction.Axis.X);

        assertEquals(Set.of(HERE, new Copy(-30000, 0)), copies(wide, min, 0));
        assertEquals(Set.of(HERE), copies(wide, 0, 0));
    }

    private static Set<Copy> copies(WorldFold fold, int minX, int minZ) {
        List<Copy> copies = DhStructureCopies.meeting(fold, minX, minZ, minX + WINDOW - 1, minZ + WINDOW - 1);
        Set<Copy> distinct = Set.copyOf(copies);
        assertEquals(distinct.size(), copies.size());
        return distinct;
    }
}
