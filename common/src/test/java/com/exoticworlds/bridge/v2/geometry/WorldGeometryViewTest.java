package com.exoticworlds.bridge.v2.geometry;

import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

import com.exoticworlds.api.v2.geometry.WorldGeometryV2;
import com.exoticworlds.core.fold.WorldFolds;
import com.exoticworlds.shape.cuboid.model.CuboidShape;

class WorldGeometryViewTest {
    @Test
    void aCuboidHasNoSpans() {
        WorldGeometryV2 geometry = GeometryBridge.of(WorldFolds.of(new CuboidShape(16, 16, 16)));

        assertThrows(IllegalStateException.class, geometry::getSpans);
    }
}
