package com.exoticworlds.core.world.shape;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.exoticworlds.shape.cuboid.model.CuboidShape;
import com.exoticworlds.shape.flat.model.FlatShape;
import com.exoticworlds.shape.flat.model.ShapeFixtures;

import net.minecraft.core.Direction;

class ShapeModelAnswersTest {
    private static final CuboidShape CUBOID = new CuboidShape(16, 24, 40);

    @Test
    void onlyAShapeOtherDimensionsFollowHasNetherScales() {
        assertEquals(List.of(1, 2, 4), ShapeFixtures.torus(64).getNetherScales());
        assertEquals(List.of(1, 2, 4), ShapeFixtures.latticeTorus(256, 256, 4).getNetherScales());
        assertEquals(List.of(1, 2, 4, 8), ShapeFixtures.cylinder(Direction.Axis.Z, 128).getNetherScales());
        assertEquals(List.of(), FlatShape.rectangle().getNetherScales());
        assertEquals(List.of(), CUBOID.getNetherScales());
    }

    @Test
    void aFlatShapeHasAPeriodPerAxisAndACuboidHasNone() {
        PeriodicShape cylinder = PeriodicShape.of(ShapeFixtures.cylinder(Direction.Axis.Z, 128));

        assertNotNull(cylinder);
        assertFalse(cylinder.isLooped(Direction.Axis.X));
        assertTrue(cylinder.isLooped(Direction.Axis.Z));
        assertEquals(128, cylinder.getWidthChunks(Direction.Axis.Z));
        assertNull(PeriodicShape.of(CUBOID));
        assertNull(PeriodicShape.of(null));
    }
}
