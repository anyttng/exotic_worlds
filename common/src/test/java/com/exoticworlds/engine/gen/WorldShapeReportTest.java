package com.exoticworlds.engine.gen;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.Test;

import com.exoticworlds.core.option.ShapeOptions;
import com.exoticworlds.core.world.shape.CarriedShape;
import com.exoticworlds.core.world.shape.DerivedDimension;
import com.exoticworlds.core.world.shape.DimensionTable;
import com.exoticworlds.shape.cuboid.model.CuboidShape;
import com.exoticworlds.shape.flat.model.ShapeFixtures;
import com.exoticworlds.core.world.shape.ShapeModel;
import com.exoticworlds.core.world.shape.StemTerrain;

import net.minecraft.core.Direction;
import net.minecraft.world.level.dimension.LevelStem;

class WorldShapeReportTest {
    private static final String SEAM_TERRAIN = ", stamped, terrain not periodic";
    private static final StemTerrain NETHER = StemTerrain.ofKey(LevelStem.NETHER);
    private static final StemTerrain END = StemTerrain.ofKey(LevelStem.END);
    private static final DerivedDimension SCALED_DIMENSION = DerivedDimension.ofKey(LevelStem.NETHER, 1.0, 8.0);

    @Test
    void aTorusNamesItsSizeThenItsTerrainThenItsNetherScale() {
        assertText(false, "identification=TORUS x=[-8..8) z=[-8..8) chunks, width 16 chunks (256 blocks)"
                + SEAM_TERRAIN + ", scale 1:2", ShapeFixtures.torus(16), NETHER, ShapeFixtures.torus(32));
    }

    @Test
    void aSkewThatMissesTheOverworldsIsBrokenAndTakesThePlaceOfTheScale() {
        assertText(true, "identification=LATTICE_TORUS x=[-12..12) z=[-12..12) chunks, width 24 chunks (384 blocks),"
                        + " skew 3 chunks" + SEAM_TERRAIN
                        + ", BROKEN nether skew: an overworld of 192 chunks skewed by 16 chunks needs a nether of"
                        + " 24 chunks skewed by 2 chunks, not 3, so portals will not line up across the Z seam",
                ShapeFixtures.latticeTorus(24, 24, 3), NETHER, ShapeFixtures.latticeTorus(192, 192, 16));
    }

    @Test
    void aNarrowCylinderEndIsBrokenOnItsLoopedAxis() {
        assertText(true, "identification=CYLINDER x=[-64..64) z=unbounded chunks, width x=128 chunks (2048 blocks)"
                        + SEAM_TERRAIN + ", BROKEN End width on the x axis: 128 chunks (2048 blocks) is under the"
                        + " 192 chunks (3072 blocks) the outer islands need, so no end cities and no elytra",
                ShapeFixtures.cylinder(Direction.Axis.X, 128), END, ShapeFixtures.cylinder(Direction.Axis.X, 32));
    }

    @Test
    void aCuboidNamesItsThreeEdgesAndNoNote() {
        CuboidShape cuboid = new CuboidShape(16, 24, 40);

        assertText(false, "identification=CUBOID a=16 chunks (256 blocks) b=24 chunks (384 blocks)"
                + " c=40 chunks (640 blocks)" + SEAM_TERRAIN, cuboid, NETHER, cuboid);
        assertText(false, "identification=CUBOID a=16 chunks (256 blocks) b=24 chunks (384 blocks)"
                + " c=40 chunks (640 blocks)" + SEAM_TERRAIN, cuboid, END, cuboid);
    }

    @Test
    void aFromOverworldEntryGivesTheReasonOfTheDerivation() {
        assertUnwrapped("the overworld's cuboid derives no shape for another dimension",
                DimensionTable.Entry.FROM_OVERWORLD, new CuboidShape(32, 32, 32));
        assertUnwrapped("coordinate scale 8.0 derives no whole-chunk width in range or whole-chunk skew from the"
                        + " overworld's width 100 chunks (1600 blocks)",
                DimensionTable.Entry.FROM_OVERWORLD, ShapeFixtures.torus(100));
    }

    @Test
    void aFromOverworldEntryUnderAnUnshapedOverworldNamesNoTable() {
        assertUnwrapped("neither it nor the overworld carries a shape", DimensionTable.Entry.FROM_OVERWORLD, null);
    }

    @Test
    void anUnwrappedEntryNamesTheTable() {
        assertUnwrapped("the overworld's dimension table leaves it unwrapped",
                DimensionTable.Entry.UNWRAPPED, ShapeFixtures.torus(32));
    }

    private static void assertUnwrapped(String reason, DimensionTable.Entry entry, @Nullable ShapeModel overworld) {
        CarriedShape carried = overworld == null ? null : new CarriedShape(null, overworld, ShapeOptions.DEFAULT);

        assertEquals(reason, WorldShapeReport.unwrappedReason(entry, carried, SCALED_DIMENSION));
    }

    private static void assertText(boolean isBroken, String text, ShapeModel shape, StemTerrain dimension,
            ShapeModel overworld) {
        assertEquals(new WorldShapeReport.Line(isBroken, text),
                WorldShapeReport.shapeText(shape, dimension, overworld, SEAM_TERRAIN));
    }
}
