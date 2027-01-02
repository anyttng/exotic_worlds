package com.exoticworlds.shape.flat.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.exoticworlds.core.world.WorldLoopSizes;
import com.exoticworlds.core.world.shape.DerivedDimension;
import com.exoticworlds.core.world.shape.ShapeReport;
import com.exoticworlds.core.world.shape.StemTerrain;
import com.exoticworlds.shape.WorldLoopPresets;
import com.exoticworlds.shape.cuboid.model.CuboidShape;

import net.minecraft.core.Direction;
import net.minecraft.world.level.dimension.LevelStem;

class FlatShapeReportTest {
    private static final int OVERWORLD_WIDTH_CHUNKS = 192;
    private static final int DIVIDING_NETHER_WIDTH_CHUNKS = 24;
    private static final int UNEVEN_OVERWORLD_WIDTH_CHUNKS = 32;
    private static final int NARROWER_NETHER_WIDTH_CHUNKS = 24;
    private static final int WIDER_NETHER_WIDTH_CHUNKS = 64;
    private static final int NARROW_END_WIDTH_CHUNKS = 128;

    @Test
    void aNetherWidthTheOverworldDividesByNamesItsScale() {
        assertEquals(", scale 1:8", FlatShapeReport.netherScaleText(
                square(OVERWORLD_WIDTH_CHUNKS), square(DIVIDING_NETHER_WIDTH_CHUNKS)));
    }

    @Test
    void aNetherWidthTheOverworldDoesNotDivideByNamesItsReducedRatio() {
        assertEquals(", scale 3:4", FlatShapeReport.netherScaleText(
                square(UNEVEN_OVERWORLD_WIDTH_CHUNKS), square(NARROWER_NETHER_WIDTH_CHUNKS)));
        assertEquals(", scale 2:1", FlatShapeReport.netherScaleText(
                square(UNEVEN_OVERWORLD_WIDTH_CHUNKS), square(WIDER_NETHER_WIDTH_CHUNKS)));
    }

    @Test
    void aCylinderNamesTheRatioOfItsLoopingAxis() {
        assertEquals(", scale 1:8", FlatShapeReport.netherScaleText(
                loopedZ(OVERWORLD_WIDTH_CHUNKS), loopedZ(DIVIDING_NETHER_WIDTH_CHUNKS)));
        assertEquals(", scale 3:4", FlatShapeReport.netherScaleText(
                loopedZ(UNEVEN_OVERWORLD_WIDTH_CHUNKS), loopedZ(NARROWER_NETHER_WIDTH_CHUNKS)));
        assertEquals(", scale 2:1", FlatShapeReport.netherScaleText(
                loopedZ(UNEVEN_OVERWORLD_WIDTH_CHUNKS), loopedZ(WIDER_NETHER_WIDTH_CHUNKS)));
    }

    @Test
    void aNetherThatLoopsOnNeitherOfTheOverworldsAxesSaysNothing() {
        assertEquals("", FlatShapeReport.netherScaleText(loopedZ(OVERWORLD_WIDTH_CHUNKS),
                WorldLoopBounds.ofWidth(Direction.Axis.X, DIVIDING_NETHER_WIDTH_CHUNKS)));
    }

    @Test
    void everyShippedPresetsNetherKeepsItsScale() {
        for (WorldLoopPresets preset : WorldLoopPresets.values()) {
            int netherWidthChunks = preset.getWidthChunks() / preset.getNetherScale();

            for (String text : List.of(
                    FlatShapeReport.netherScaleText(square(preset.getWidthChunks()), square(netherWidthChunks)),
                    FlatShapeReport.netherScaleText(loopedZ(preset.getWidthChunks()), loopedZ(netherWidthChunks)))) {
                assertEquals(", scale 1:" + preset.getNetherScale(), text, preset.getId());
            }
        }
    }

    @Test
    void aNetherSkewedByTheOverworldsSkewOverTheScaleSaysNothing() {
        assertEquals(ShapeReport.Note.NONE, FlatShapeReport.netherSkewNote(
                FlatShape.latticeTorus(square(OVERWORLD_WIDTH_CHUNKS), 16),
                FlatShape.latticeTorus(square(DIVIDING_NETHER_WIDTH_CHUNKS), 2)));
        assertEquals(ShapeReport.Note.NONE, FlatShapeReport.netherSkewNote(
                ShapeFixtures.torus(square(OVERWORLD_WIDTH_CHUNKS)), ShapeFixtures.torus(
                        square(DIVIDING_NETHER_WIDTH_CHUNKS))));
    }

    @Test
    void aNetherSkewThatDoesNotMatchTheOverworldsIsNamedAsBroken() {
        ShapeReport.Note note = FlatShapeReport.netherSkewNote(
                FlatShape.latticeTorus(square(OVERWORLD_WIDTH_CHUNKS), 16),
                FlatShape.latticeTorus(square(DIVIDING_NETHER_WIDTH_CHUNKS), 3));

        assertTrue(note.isBroken(), note.text());
        assertTrue(note.text().contains("skewed by 16"), note.text());
        assertTrue(note.text().contains("skewed by 2 chunks, not 3"), note.text());
    }

    @Test
    void anOverworldSkewTheScaleDoesNotDivideIsNamedAsBroken() {
        ShapeReport.Note note = FlatShapeReport.netherSkewNote(
                FlatShape.latticeTorus(square(OVERWORLD_WIDTH_CHUNKS), 5),
                ShapeFixtures.torus(square(DIVIDING_NETHER_WIDTH_CHUNKS)));

        assertTrue(note.isBroken(), note.text());
        assertTrue(note.text().contains("skewed by 5/8 chunks, not 0"), note.text());
    }

    @Test
    void aNetherSkewScaledByTheWidthRatioOfUnevenWidthsSaysNothing() {
        assertEquals(ShapeReport.Note.NONE, FlatShapeReport.netherSkewNote(
                FlatShape.latticeTorus(square(UNEVEN_OVERWORLD_WIDTH_CHUNKS), 4),
                FlatShape.latticeTorus(square(NARROWER_NETHER_WIDTH_CHUNKS), 3)));
        assertEquals(ShapeReport.Note.NONE, FlatShapeReport.netherSkewNote(
                FlatShape.latticeTorus(square(UNEVEN_OVERWORLD_WIDTH_CHUNKS), 4),
                FlatShape.latticeTorus(square(WIDER_NETHER_WIDTH_CHUNKS), 8)));
    }

    @Test
    void aNetherSkewThatMissesTheWidthRatioOfUnevenWidthsIsNamedAsBroken() {
        ShapeReport.Note note = FlatShapeReport.netherSkewNote(
                FlatShape.latticeTorus(square(UNEVEN_OVERWORLD_WIDTH_CHUNKS), 4),
                FlatShape.latticeTorus(square(NARROWER_NETHER_WIDTH_CHUNKS), 2));

        assertTrue(note.isBroken(), note.text());
        assertTrue(note.text().contains("skewed by 3 chunks, not 2"), note.text());
    }

    @Test
    void anEndAtTheOuterIslandThresholdSaysNothing() {
        assertEquals(ShapeReport.Note.NONE,
                FlatShapeReport.endWidthNote(square(WorldLoopSizes.END_MIN_WIDTH_CHUNKS)));
    }

    @Test
    void anEndBelowTheOuterIslandThresholdIsNamedAsBroken() {
        ShapeReport.Note note = FlatShapeReport.endWidthNote(square(NARROW_END_WIDTH_CHUNKS));

        assertTrue(note.isBroken(), note.text());
        assertTrue(note.text().contains(WorldLoopSizes.describe(NARROW_END_WIDTH_CHUNKS)), note.text());
        assertTrue(note.text().contains(WorldLoopSizes.describe(WorldLoopSizes.END_MIN_WIDTH_CHUNKS)), note.text());
    }

    @Test
    void aDimensionWithEndTerrainIsHeldToTheThresholdAndOneWithoutIsNot() {
        FlatShapeReport narrow = new FlatShapeReport(ShapeFixtures.torus(NARROW_END_WIDTH_CHUNKS));

        assertEquals(List.of(FlatShapeReport.endWidthNote(square(NARROW_END_WIDTH_CHUNKS))),
                narrow.getNotes(new StemTerrain(LevelStem.OVERWORLD, true), null));
        assertEquals(List.of(), narrow.getNotes(new StemTerrain(LevelStem.OVERWORLD, false), null));
    }

    @Test
    void aCylinderEndIsHeldToTheThresholdOnItsLoopingAxis() {
        ShapeReport.Note note = FlatShapeReport.endWidthNote(loopedZ(NARROW_END_WIDTH_CHUNKS));

        assertTrue(note.isBroken(), note.text());
        assertTrue(note.text().contains(Direction.Axis.Z.getName()), note.text());
        assertEquals(ShapeReport.Note.NONE,
                FlatShapeReport.endWidthNote(loopedZ(WorldLoopSizes.END_MIN_WIDTH_CHUNKS)));
    }

    @Test
    void everyShippedPresetsEndClearsTheThreshold() {
        for (WorldLoopPresets preset : WorldLoopPresets.values()) {
            assertEquals(ShapeReport.Note.NONE,
                    FlatShapeReport.endWidthNote(square(preset.getEndWidthChunks())), preset.getId());
            assertEquals(ShapeReport.Note.NONE,
                    FlatShapeReport.endWidthNote(loopedZ(preset.getEndWidthChunks())), preset.getId());
        }
    }

    @Test
    void anUnderivedDimensionNamesItsScaleAndTheOverworldsSize() {
        DerivedDimension nether = DerivedDimension.ofKey(LevelStem.NETHER, 1.0, 8.0);

        assertEquals("coordinate scale 8.0 derives no whole-chunk width in range or whole-chunk skew from the"
                        + " overworld's width x=256 chunks (4096 blocks) z=128 chunks (2048 blocks), skew 12 chunks",
                ShapeFixtures.latticeTorus(256, 128, 12).getReport().describeUnderived(nether));
        assertEquals("the overworld's cuboid derives no shape for another dimension",
                new CuboidShape(16, 24, 40).getReport().describeUnderived(nether));
    }

    private static WorldLoopBounds square(int widthChunks) {
        return WorldLoopBounds.ofWidth(widthChunks);
    }

    private static WorldLoopBounds loopedZ(int widthChunks) {
        return WorldLoopBounds.ofWidth(Direction.Axis.Z, widthChunks);
    }
}
