package com.exoticworlds.shape.flat.seam;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import org.junit.jupiter.api.Test;

import com.exoticworlds.shape.flat.model.FlatShape;
import com.exoticworlds.shape.flat.model.ShapeFixtures;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.fold.WorldFolds;
import com.exoticworlds.shape.flat.model.WorldLoopBounds;
import com.exoticworlds.shape.flat.model.WorldLoopBounds.AxisBounds;
import com.exoticworlds.shape.flat.fold.PeriodicFold;

import net.minecraft.world.phys.Vec3;

class LatticeArrivalMapperTest {
    private static final double DECLARED = 0.125;

    private static WorldFold xOnly(int minChunk, int maxChunk) {
        return WorldFolds.of(ShapeFixtures.cylinder(
                new WorldLoopBounds(new AxisBounds.Looped(minChunk, maxChunk), AxisBounds.Unbounded.INSTANCE)));
    }

    private static Vec3 map(WorldFold source, WorldFold destination, Vec3 position, double declaredScale) {
        return new LatticeArrivalMapper(PeriodicFold.require(destination)).map(source, position, declaredScale);
    }

    @Test
    void aWorldLoopedInOneAxisScalesThatAxisAndDeclaresTheOther() {
        Vec3 mapped = map(xOnly(-32, 32), xOnly(-4, 4), new Vec3(256.0, 70.0, 800.0), DECLARED);

        assertEquals(256.0 * (8 * 16) / (64 * 16), mapped.x);
        assertEquals(70.0, mapped.y);
        assertEquals(800.0 * DECLARED, mapped.z);
    }

    @Test
    void anUnwrappedWorldMapsByTheDeclaredScaleAlone() {
        Vec3 mapped = map(WorldFolds.NOOP, WorldFolds.NOOP, new Vec3(80.0, 70.0, -160.0), DECLARED);

        assertEquals(80.0 * DECLARED, mapped.x);
        assertEquals(70.0, mapped.y);
        assertEquals(-160.0 * DECLARED, mapped.z);
    }

    @Test
    void aPositionThatMapsToItselfComesBackUntouched() {
        WorldFold world = xOnly(-32, 32);
        Vec3 position = new Vec3(100.0, 70.0, -3000.0);

        assertSame(position, map(world, world, position, 1.0));
    }

    @Test
    void twoCopiesOnASkewedWorldMapToOnePointOfItsScaledLattice() {
        WorldFold overworld = WorldFolds.of(FlatShape.latticeTorus(WorldLoopBounds.ofWidth(64), 8));
        WorldFold nether = WorldFolds.of(FlatShape.latticeTorus(WorldLoopBounds.ofWidth(8), 1));
        Vec3 position = new Vec3(100.0, 70.0, 300.0);
        Vec3 copy = position.add(8 * 16, 0.0, 64 * 16);

        Vec3 mapped = map(overworld, nether, position, DECLARED);

        assertEquals(new Vec3(12.5, 70.0, 37.5), mapped);
        assertEquals(mapped, map(overworld, nether, copy, DECLARED));
    }
}
