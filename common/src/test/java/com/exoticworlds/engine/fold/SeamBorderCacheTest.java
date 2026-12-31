package com.exoticworlds.engine.fold;

import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.fold.WorldFolds;
import com.exoticworlds.shape.cuboid.model.CuboidShape;
import com.exoticworlds.shape.flat.model.ShapeFixtures;
import com.exoticworlds.shape.flat.model.WorldLoopBounds;
import com.exoticworlds.shape.StartupRegistrations;
import com.exoticworlds.shape.cuboid.border.CuboidBorder;
import com.exoticworlds.shape.flat.border.LatticeBorder;

class SeamBorderCacheTest {
    private static final double HALF = 50.0;
    private static final WorldFold TORUS = WorldFolds.of(ShapeFixtures.torus(WorldLoopBounds.ofWidth(32)));
    private static final WorldFold CUBOID = WorldFolds.of(new CuboidShape(16, 16, 16));

    @BeforeAll
    static void registerShapes() {
        StartupRegistrations.options();
    }

    @Test
    void theBorderIsKeptWhileItsEdgesAndTheFoldStand() {
        SeamBorderCache cache = new SeamBorderCache();

        assertSame(cache.get(TORUS, -HALF, HALF, -HALF, HALF), cache.get(TORUS, -HALF, HALF, -HALF, HALF));
    }

    @Test
    void anyMovedEdgeGetsANewBorder() {
        SeamBorderCache cache = new SeamBorderCache();
        double moved = HALF + 1.0;
        SeamBorder first = cache.get(TORUS, -HALF, HALF, -HALF, HALF);

        assertNotSame(first, cache.get(TORUS, -moved, HALF, -HALF, HALF));
        first = cache.get(TORUS, -HALF, HALF, -HALF, HALF);
        assertNotSame(first, cache.get(TORUS, -HALF, moved, -HALF, HALF));
        first = cache.get(TORUS, -HALF, HALF, -HALF, HALF);
        assertNotSame(first, cache.get(TORUS, -HALF, HALF, -moved, HALF));
        first = cache.get(TORUS, -HALF, HALF, -HALF, HALF);
        assertNotSame(first, cache.get(TORUS, -HALF, HALF, -HALF, moved));
    }

    @Test
    void anotherFoldGetsTheBorderOfItsOwnShape() {
        SeamBorderCache cache = new SeamBorderCache();

        assertInstanceOf(LatticeBorder.class, cache.get(TORUS, -HALF, HALF, -HALF, HALF));
        assertInstanceOf(CuboidBorder.class, cache.get(CUBOID, -HALF, HALF, -HALF, HALF));
    }
}
