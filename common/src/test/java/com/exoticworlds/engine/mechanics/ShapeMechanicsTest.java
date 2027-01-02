package com.exoticworlds.engine.mechanics;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.fold.WorldFolds;
import com.exoticworlds.shape.cuboid.model.CuboidShape;
import com.exoticworlds.shape.flat.model.FlatShape;
import com.exoticworlds.shape.flat.model.ShapeFixtures;
import com.exoticworlds.core.world.shape.ShapeKinds;
import com.exoticworlds.shape.flat.model.WorldLoopBounds.AxisBounds;
import com.exoticworlds.shape.flat.model.WorldLoopBounds;
import com.exoticworlds.shape.StartupRegistrations;
import com.exoticworlds.shape.cuboid.CuboidMechanics;
import com.exoticworlds.shape.flat.FlatMechanics;

class ShapeMechanicsTest {
    private static final WorldLoopBounds SQUARE = WorldLoopBounds.ofWidth(32);
    private static final WorldLoopBounds X_ONLY =
            new WorldLoopBounds(new AxisBounds.Looped(-16, 16), AxisBounds.Unbounded.INSTANCE);
    private static final CuboidShape CUBOID = new CuboidShape(16, 16, 16);

    @BeforeAll
    static void registerShapes() {
        StartupRegistrations.options();
    }

    @Test
    void everyFlatFoldAnswersTheFlatMechanicsOfItself() {
        for (WorldFold fold : List.of(
                WorldFolds.NOOP,
                WorldFolds.of(ShapeFixtures.torus(SQUARE)),
                WorldFolds.of(ShapeFixtures.cylinder(X_ONLY)),
                WorldFolds.of(FlatShape.latticeTorus(SQUARE, 5)))) {
            assertSame(fold, assertInstanceOf(FlatMechanics.class, ShapeMechanics.of(fold)).fold());
        }
    }

    @Test
    void theCuboidFoldAnswersTheCuboidMechanicsOfItself() {
        WorldFold fold = WorldFolds.of(CUBOID);

        assertSame(fold, assertInstanceOf(CuboidMechanics.class, ShapeMechanics.of(fold)).fold());
    }

    @Test
    void aFoldBuildsItsMechanicsOnce() {
        WorldFold fold = WorldFolds.of(ShapeFixtures.torus(SQUARE));

        assertSame(ShapeMechanics.of(fold), ShapeMechanics.of(fold));
        assertNotSame(ShapeMechanics.of(fold), ShapeMechanics.of(WorldFolds.of(ShapeFixtures.torus(SQUARE))));
    }

    @Test
    void anOpenPlaneHasNoNoiseScaleSpan() {
        assertTrue(ShapeMechanics.of(WorldFolds.NOOP).getNoiseScaleSpan().isEmpty());
    }

    @Test
    void everyFoldClassHasItsMechanicsRegistered() {
        assertDoesNotThrow(() -> ShapeMechanicsRegistry.requireRegistered(ShapeKinds.getFoldTypes()));
    }

    @Test
    void aFoldClassWithoutMechanicsIsRefusedByName() {
        IllegalStateException refusal = assertThrows(IllegalStateException.class,
                () -> ShapeMechanicsRegistry.requireRegistered(List.of(WorldFold.class)));

        assertTrue(refusal.getMessage().contains(WorldFold.class.getSimpleName()));
    }
}
