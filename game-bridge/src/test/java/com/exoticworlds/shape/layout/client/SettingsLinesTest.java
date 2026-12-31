package com.exoticworlds.shape.layout.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Arrays;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import com.exoticworlds.core.option.ShapeOptions;
import com.exoticworlds.shape.cuboid.model.CuboidShape;
import com.exoticworlds.shape.flat.model.ShapeFixtures;
import com.exoticworlds.shape.StartupRegistrations;
import com.exoticworlds.shape.dimension.DeclaredShapes;
import com.exoticworlds.shape.layout.DimensionLayout;
import com.exoticworlds.shape.layout.WorldLayout;

import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;

class SettingsLinesTest {
    private static final String KEY_PREFIX = "gui.exotic_worlds.world_shape_settings.";

    private static final ShapeOptions PLAIN = ShapeOptions.DEFAULT;

    @BeforeAll
    static void registerShapes() {
        StartupRegistrations.options();
    }

    @Test
    void aTorusNamesItsSizeInEveryDimension() {
        DimensionLayout overworld = DimensionLayout.shaped(DeclaredShapes.TORUS, ShapeFixtures.torus(64), PLAIN);

        assertEquals(List.of(
                "shape.torus[], 64 × 64",
                "shape.from_overworld[], shape.torus[], 16 × 16",
                "shape.from_overworld[], shape.torus[], 240 × 240"), linesOf(overworld, 4));
    }

    @Test
    void aShiftedTorusNamesItsShiftWhereTheDimensionKeepsIt() {
        DimensionLayout overworld =
                DimensionLayout.shaped(DeclaredShapes.TORUS, ShapeFixtures.latticeTorus(64, 96, 8), PLAIN);

        assertEquals(List.of(
                "shape.torus[], 64 × 96, summary.shift[8]",
                "shape.from_overworld[], shape.torus[], 16 × 24, summary.shift[2]",
                "shape.from_overworld[], shape.torus[], 240 × 272"), linesOf(overworld, 4));
    }

    @Test
    void aCylinderNamesItsLoopingAxisInEveryDimension() {
        DimensionLayout overworld = DimensionLayout.shaped(DeclaredShapes.CYLINDER,
                ShapeFixtures.cylinder(Direction.Axis.Z, 128), PLAIN);

        assertEquals(List.of(
                "shape.cylinder[] Z, 128",
                "shape.from_overworld[], shape.cylinder[] Z, 16",
                "shape.from_overworld[], shape.cylinder[] Z, 304"), linesOf(overworld, 8));
    }

    @Test
    void aCuboidNamesItsEdgesAndLeavesTheOtherDimensionsNormal() {
        DimensionLayout overworld =
                DimensionLayout.shaped(DeclaredShapes.CUBOID, new CuboidShape(16, 24, 40), PLAIN);

        assertEquals(List.of(
                "shape.cuboid[], 16 × 24 × 40",
                "shape.from_overworld[], shape.normal[]",
                "shape.from_overworld[], shape.normal[]"), linesOf(overworld, 8));
    }

    private static List<String> linesOf(DimensionLayout overworld, int netherScale) {
        WorldLayout layout = new WorldLayout(overworld, DimensionLayout.fromOverworld(PLAIN),
                DimensionLayout.fromOverworld(PLAIN), Map.of(), netherScale);
        return List.of(
                textOf(SettingsLines.summary(layout.overworld(), layout.overworld().spans(), true)),
                textOf(SettingsLines.summary(layout.nether(), layout.getNetherSpans(), true)),
                textOf(SettingsLines.summary(layout.end(), layout.getEndSpans(), true)));
    }

    private static String textOf(Component line) {
        StringBuilder text = new StringBuilder(line.getContents() instanceof TranslatableContents translated
                ? translated.getKey().replace(KEY_PREFIX, "") + Arrays.toString(translated.getArgs())
                : line.plainCopy().getString());
        line.getSiblings().forEach(sibling -> text.append(textOf(sibling)));
        return text.toString();
    }
}
