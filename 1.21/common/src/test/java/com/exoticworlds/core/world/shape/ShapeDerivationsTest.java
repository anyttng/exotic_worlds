package com.exoticworlds.core.world.shape;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import com.exoticworlds.core.world.WorldLoopSizes;
import com.exoticworlds.shape.cuboid.model.CuboidShape;
import com.exoticworlds.shape.flat.model.FlatShape;
import com.exoticworlds.shape.flat.model.ShapeFixtures;
import com.exoticworlds.shape.flat.model.WorldLoopBounds;
import com.exoticworlds.shape.StartupRegistrations;
import com.exoticworlds.shape.dimension.DeclaredShapes;

import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.dimension.LevelStem;

class ShapeDerivationsTest {
    private static final ResourceLocation UNREGISTERED = ResourceLocation.fromNamespaceAndPath("example_mod", "unregistered");

    private static final FlatShape OVERWORLD = ShapeFixtures.torus(64);

    private static final ResourceKey<LevelStem> MOD_STEM =
            ResourceKey.create(Registries.LEVEL_STEM, ResourceLocation.fromNamespaceAndPath("example_mod", "islands"));

    private static final boolean IS_END_TERRAIN = true;

    @BeforeAll
    static void registerShapes() {
        StartupRegistrations.options();
    }

    @Test
    void aDerivedStemScalesTheSkewWithTheWidths() {
        FlatShape overworld = FlatShape.latticeTorus(WorldLoopBounds.ofWidths(256, 128), 16);

        assertEquals(FlatShape.latticeTorus(WorldLoopBounds.ofWidths(32, 16), 2),
                ShapeDerivations.deriveShape(null, overworld, DerivedDimension.ofKey(LevelStem.NETHER, 1.0, 8.0)));
    }

    @Test
    void aSkewThatScalesToNoWholeChunkDerivesNothing() {
        FlatShape overworld = FlatShape.latticeTorus(WorldLoopBounds.ofWidths(256, 128), 12);

        assertNull(ShapeDerivations.deriveShape(null, overworld, DerivedDimension.ofKey(LevelStem.NETHER, 1.0, 8.0)));
    }

    @Test
    void aWorldWithoutAStoredShapeIdKeepsTheOldEndOfTheOverworldsWidth() {
        assertEquals(OVERWORLD, ShapeDerivations.deriveShape(null, OVERWORLD,
                DerivedDimension.ofKey(LevelStem.END, 1.0, 1.0)));
    }

    @Test
    void aTorusDerivesItsEndByTheLoopRule() {
        int endWidthChunks = WorldLoopSizes.endWidthChunksFor(64);

        assertEquals(FlatShape.unskewed(WorldLoopBounds.ofWidths(endWidthChunks, endWidthChunks)),
                ShapeDerivations.deriveShape(DeclaredShapes.TORUS, OVERWORLD,
                        DerivedDimension.ofKey(LevelStem.END, 1.0, 1.0)));
    }

    @Test
    void aCylinderDerivesItsEndOnItsOneLoopedAxis() {
        FlatShape cylinder = ShapeFixtures.cylinder(Direction.Axis.X, 64);

        assertEquals(FlatShape.unskewed(WorldLoopBounds.ofWidth(Direction.Axis.X, WorldLoopSizes.endWidthChunksFor(64))),
                ShapeDerivations.deriveShape(DeclaredShapes.CYLINDER, cylinder,
                        DerivedDimension.ofKey(LevelStem.END, 1.0, 1.0)));
    }

    @Test
    void aModDimensionWithEndTerrainDerivesItsWidthByTheEndRule() {
        int endWidthChunks = WorldLoopSizes.endWidthChunksFor(64);

        assertEquals(FlatShape.unskewed(WorldLoopBounds.ofWidths(endWidthChunks, endWidthChunks)),
                ShapeDerivations.deriveShape(DeclaredShapes.TORUS, OVERWORLD,
                        new DerivedDimension(MOD_STEM, IS_END_TERRAIN, 1.0, 1.0)));
    }

    @Test
    void aModDimensionWithoutEndTerrainTakesTheScaledCopy() {
        assertEquals(OVERWORLD, ShapeDerivations.deriveShape(DeclaredShapes.TORUS, OVERWORLD,
                new DerivedDimension(MOD_STEM, !IS_END_TERRAIN, 1.0, 1.0)));
    }

    @Test
    void aShapeWithNoRuleOfItsOwnTakesTheScaledCopy() {
        assertEquals(ShapeFixtures.torus(16),
                ShapeDerivations.deriveShape(UNREGISTERED, ShapeFixtures.torus(128),
                        DerivedDimension.ofKey(LevelStem.NETHER, 1.0, 8.0)));
        assertEquals(OVERWORLD, ShapeDerivations.deriveShape(UNREGISTERED, OVERWORLD,
                DerivedDimension.ofKey(LevelStem.END, 1.0, 1.0)));
    }

    @Test
    void aCuboidOverworldDerivesNothing() {
        assertNull(ShapeDerivations.deriveShape(DeclaredShapes.CUBOID, new CuboidShape(16, 24, 40),
                DerivedDimension.ofKey(LevelStem.NETHER, 1.0, 8.0)));
    }

    @Test
    void aMirroredOverworldDerivesNothing() {
        FlatShape mirrored = ShapeFixtures.mirrored(WorldLoopBounds.ofWidth(Direction.Axis.Z, 64), Direction.Axis.X, 0);

        assertNull(ShapeDerivations.deriveShape(DeclaredShapes.CYLINDER, mirrored,
                DerivedDimension.ofKey(LevelStem.END, 1.0, 1.0)));
    }

    @Test
    void anOverworldThatLoopsNoAxisDerivesNothing() {
        assertNull(ShapeDerivations.deriveShape(DeclaredShapes.TORUS, FlatShape.rectangle(),
                DerivedDimension.ofKey(LevelStem.END, 1.0, 1.0)));
    }
}
