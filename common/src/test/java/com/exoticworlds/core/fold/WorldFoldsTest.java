package com.exoticworlds.core.fold;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

import com.exoticworlds.core.option.ShapeOption;
import com.exoticworlds.core.option.ShapeOptions;
import com.exoticworlds.core.world.ChunkPositions;
import com.exoticworlds.shape.flat.model.FlatShape;
import com.exoticworlds.shape.flat.model.ShapeFixtures;
import com.exoticworlds.core.world.shape.ShapeModel;
import com.exoticworlds.shape.flat.model.WorldLoopBounds.AxisBounds;
import com.exoticworlds.shape.flat.model.WorldLoopBounds;
import com.exoticworlds.core.world.WorldLoopSizes;
import com.exoticworlds.shape.WorldLoopPresets;
import com.exoticworlds.shape.flat.fold.DeckGroupFold;
import com.exoticworlds.shape.flat.fold.PeriodicFold;
import com.exoticworlds.shape.flat.fold.PeriodicFolds;
import com.exoticworlds.shape.flat.fold.WorldLoopFold;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.ChunkPos;

class WorldFoldsTest {
    private static final int SQUARE_CHUNKS = 32;
    private static final WorldLoopBounds SQUARE = WorldLoopBounds.ofWidth(SQUARE_CHUNKS);
    private static final WorldLoopBounds X_ONLY =
            new WorldLoopBounds(new AxisBounds.Looped(-16, 16), AxisBounds.Unbounded.INSTANCE);
    private static final WorldLoopBounds Z_ONLY =
            new WorldLoopBounds(AxisBounds.Unbounded.INSTANCE, new AxisBounds.Looped(-16, 16));

    private static final int LAPS_OUT = 3;
    private static final int LAPS_OUT_CHUNKS = LAPS_OUT * SQUARE_CHUNKS + SQUARE_CHUNKS / 2;
    private static final int LAPS_OUT_BLOCKS = SectionPos.sectionToBlockCoord(LAPS_OUT_CHUNKS);
    private static final int STEP_CHUNKS = 3;
    private static final int STEP_BLOCKS = 29;

    private static final ShapeOption<Boolean> OPTION = new ShapeOption<>("test_option", 0, Codec.BOOL, false);

    private static List<FlatShape> decomposable() {
        return List.of(
                FlatShape.rectangle(),
                ShapeFixtures.cylinder(X_ONLY),
                ShapeFixtures.cylinder(Z_ONLY),
                ShapeFixtures.torus(SQUARE));
    }

    private static final FlatShape SKEWED = FlatShape.latticeTorus(SQUARE, 5);

    private static List<FlatShape> mirrored() {
        return List.of(
                ShapeFixtures.mirrored(Z_ONLY, Direction.Axis.X, 3),
                ShapeFixtures.mirrored(SQUARE, Direction.Axis.Z, -7));
    }

    private static List<FlatShape> coupled() {
        return Stream.concat(Stream.of(SKEWED), mirrored().stream()).toList();
    }

    @Test
    void aWorldTooNarrowToGenerateIsRefused() {
        assertTrue(ShapeFixtures.torus(WorldLoopBounds.ofWidth(8)).verifyGeneratable().isError());
        assertTrue(ShapeFixtures.cylinder(WorldLoopBounds.ofWidth(Direction.Axis.X, 8)).verifyGeneratable()
                .isError());
    }

    @Test
    void aWorldAtTheGenerationFloorAndAnEndlessAxisAreAccepted() {
        assertTrue(ShapeFixtures.torus(WorldLoopBounds.ofWidth(WorldLoopSizes.MIN_WIDTH_CHUNKS)).verifyGeneratable()
                .result().isPresent());
        assertTrue(FlatShape.rectangle().verifyGeneratable().result().isPresent());
    }

    @Test
    void everyShippedPresetClearsTheGenerationFloor() {
        for (WorldLoopPresets preset : WorldLoopPresets.values()) {
            for (int widthChunks : new int[] {preset.getWidthChunks(), preset.getEndWidthChunks(),
                    preset.getWidthChunks() / preset.getNetherScale()}) {
                assertTrue(ShapeFixtures.torus(WorldLoopBounds.ofWidth(widthChunks)).verifyGeneratable().result().isPresent(),
                        preset.getId());
            }
        }
    }

    @Test
    void theFoldContractIsNotHeldToTheGenerationFloor() {
        assertTrue(ShapeFixtures.torus(WorldLoopBounds.ofWidth(8)).verifyFoldable()
                .result().isPresent(),
                "narrow worlds are the arithmetic fixtures of half this suite; a width floor here breaks them");
    }

    @Test
    void aDecomposableShapeGetsAFoldOverItsOwnBounds() {
        for (FlatShape shape : decomposable()) {
            assertEquals(shape.bounds(), PeriodicFolds.of(shape).getBounds(), shape.toString());
        }
    }

    @Test
    void anUnboundedShapeStillGetsAFoldThatKnowsItDoesNotWrap() {
        assertFalse(WorldFolds.of(FlatShape.rectangle()).isWrapped());
        assertTrue(WorldFolds.of(ShapeFixtures.cylinder(X_ONLY)).isWrapped());
    }

    @Test
    void aShapeLoopingOneAxisCarriesTheOptionsItWasBuiltWith() {
        FlatShape cylinder = ShapeFixtures.cylinder(X_ONLY);
        ShapeOptions chosen = ShapeOptions.DEFAULT.with(OPTION, true);

        assertTrue(WorldFolds.of(cylinder, chosen).getOptions().get(OPTION));
        assertTrue(new DeckGroupFold(cylinder, chosen).getOptions().get(OPTION));
    }

    @Test
    void noopIsTheRectanglesFold() {
        assertFalse(WorldFolds.NOOP.isWrapped());
        assertEquals(WorldLoopBounds.UNBOUNDED, PeriodicFolds.NOOP.getBounds());
        assertTrue(PeriodicFolds.NOOP.isDecomposedPerAxis());
    }

    @Test
    void aMirroredShapeIsRefusedAndNamed() {
        for (FlatShape shape : mirrored()) {
            IllegalArgumentException refused =
                    assertThrows(IllegalArgumentException.class, () -> WorldFolds.of(shape), shape.toString());
            assertTrue(refused.getMessage().contains(shape.getIdentification().toString()), refused.getMessage());
        }
    }

    @Test
    void aSkewedShapeGetsTheDeckGroupFoldOverItsLattice() {
        PeriodicFold fold = PeriodicFolds.of(SKEWED, ShapeOptions.DEFAULT.with(OPTION, true));

        assertTrue(fold instanceof DeckGroupFold, fold.getClass().getName());
        assertEquals(SKEWED.bounds(), fold.getBounds());
        assertFalse(fold.isDecomposedPerAxis());
        assertEquals(SKEWED.skewChunks(), fold.getChunkLattice().getSkew());
        assertTrue(fold.getOptions().get(OPTION));
    }

    @Test
    void aDecomposableShapeKeepsThePerAxisFold() {
        for (FlatShape shape : decomposable()) {
            assertTrue(WorldFolds.of(shape) instanceof WorldLoopFold, shape.toString());
        }
    }

    @Test
    void theFixturesSplitExactlyOnTheCapabilityFlag() {
        decomposable().forEach(shape -> assertTrue(shape.isDecomposedPerAxis(), shape.toString()));
        coupled().forEach(shape -> assertFalse(shape.isDecomposedPerAxis(), shape.toString()));
    }

    @Test
    void theLocalIndexFloorSeparatesASkewFromAMirror() {
        assertSame(SKEWED, SKEWED.verifyFoldable().getOrThrow());

        for (FlatShape shape : mirrored()) {
            DataResult<ShapeModel> result = shape.verifyFoldable();
            assertTrue(result.isError(), shape.toString());
            assertTrue(result.error().orElseThrow().message().contains(shape.getIdentification().toString()),
                    result.toString());
        }
    }

    @Test
    void everyShapeThatLosesItsLocalIndicesAlsoFailsToDecompose() {
        for (FlatShape shape : Stream.concat(decomposable().stream(), coupled().stream()).toList()) {
            if (!shape.isPreservingLocalIndices()) {
                assertFalse(shape.isDecomposedPerAxis(), shape.toString());
            }
        }
    }

    @Test
    void theFoldableGatePassesEveryShapeTheEngineCanCarry() {
        for (FlatShape shape : Stream.concat(decomposable().stream(), Stream.of(SKEWED)).toList()) {
            assertSame(shape, shape.verifyFoldable().getOrThrow(), shape.toString());
        }
    }

    @Test
    void foldingXFirstLeavesTheFoldOfZUnchanged() {
        for (FlatShape shape : Stream.concat(decomposable().stream(), Stream.of(SKEWED)).toList()) {
            WorldFold fold = WorldFolds.of(shape);
            for (int x = -LAPS_OUT_BLOCKS; x <= LAPS_OUT_BLOCKS; x += STEP_BLOCKS) {
                for (int z = -LAPS_OUT_BLOCKS; z <= LAPS_OUT_BLOCKS; z += STEP_BLOCKS) {
                    long folded = fold.foldBlockNode(BlockPos.asLong(x, 0, z));
                    long xFirst = fold.foldBlockNode(BlockPos.asLong(BlockPos.getX(folded), 0, z));
                    assertEquals(BlockPos.getZ(folded), BlockPos.getZ(xFirst), shape + " block " + x + ", " + z);
                }
            }

            for (int x = -LAPS_OUT_CHUNKS; x <= LAPS_OUT_CHUNKS; x += STEP_CHUNKS) {
                for (int z = -LAPS_OUT_CHUNKS; z <= LAPS_OUT_CHUNKS; z += STEP_CHUNKS) {
                    long folded = fold.foldChunkKey(ChunkPositions.pack(x, z));
                    long xFirst = fold.foldChunkKey(ChunkPositions.pack(ChunkPos.getX(folded), z));
                    assertEquals(ChunkPos.getZ(folded), ChunkPos.getZ(xFirst), shape + " chunk " + x + ", " + z);
                }
            }
        }
    }
}
