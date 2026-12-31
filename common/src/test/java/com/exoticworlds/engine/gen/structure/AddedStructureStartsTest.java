package com.exoticworlds.engine.gen.structure;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.fold.WorldFolds;
import com.exoticworlds.core.world.ChunkPositions;
import com.exoticworlds.shape.cuboid.fold.CuboidAtlas;
import com.exoticworlds.shape.cuboid.fold.CuboidFixtures;
import com.exoticworlds.shape.flat.model.FlatShape;
import com.exoticworlds.shape.flat.model.ShapeFixtures;
import com.exoticworlds.shape.flat.model.WorldLoopBounds.AxisBounds;
import com.exoticworlds.shape.flat.model.WorldLoopBounds;

import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadType;

class AddedStructureStartsTest {
    private static final int SPACING_CHUNKS = 3;
    private static final int SEPARATION = 1;
    private static final int SALT = 14357617;
    private static final long SEED = 0x5EEDL;
    private static final int SCANNED_CELLS = 40;
    private static final int SKEW_CHUNKS = 5;
    private static final int CUBOID_EDGE_CHUNKS = 16;
    private static final RandomSpreadStructurePlacement PLACEMENT =
            new RandomSpreadStructurePlacement(SPACING_CHUNKS, SEPARATION, RandomSpreadType.LINEAR, SALT);

    static Stream<WorldFold> finiteWorlds() {
        WorldLoopBounds uneven = ShapeFixtures.loopedBounds(-17, 15, -8, 21);
        return Stream.of(
                WorldFolds.of(ShapeFixtures.torus(uneven)),
                WorldFolds.of(FlatShape.latticeTorus(uneven, SKEW_CHUNKS)),
                CuboidFixtures.cuboidFold(CuboidAtlas.of(CUBOID_EDGE_CHUNKS, CUBOID_EDGE_CHUNKS, CUBOID_EDGE_CHUNKS,
                        CuboidFixtures.MIN_CHUNK_X, CuboidFixtures.MIN_CHUNK_Z)));
    }

    @ParameterizedTest
    @MethodSource("finiteWorlds")
    void everyPickInsideTheWorldIsListedOnce(WorldFold fold) {
        List<ChunkPos> expected = new ArrayList<>();
        for (int cellX = -SCANNED_CELLS; cellX <= SCANNED_CELLS; cellX++) {
            for (int cellZ = -SCANNED_CELLS; cellZ <= SCANNED_CELLS; cellZ++) {
                ChunkPos pick = PLACEMENT.getPotentialStructureChunk(SEED, cellX * SPACING_CHUNKS, cellZ * SPACING_CHUNKS);
                if (!fold.isOver(pick)) {
                    expected.add(pick);
                }
            }
        }

        assertEquals(sorted(expected), sorted(AddedStructureStarts.pickedChunks(fold, PLACEMENT, SEED)));
    }

    @Test
    void aWorldWithAnOpenAxisIsRefused() {
        WorldFold cylinder = WorldFolds.of(ShapeFixtures.cylinder(
                new WorldLoopBounds(new AxisBounds.Looped(-16, 16), AxisBounds.Unbounded.INSTANCE)));

        assertThrows(IllegalStateException.class, () -> AddedStructureStarts.pickedChunks(cylinder, PLACEMENT, SEED));
    }

    private static List<ChunkPos> sorted(List<ChunkPos> chunks) {
        return chunks.stream().sorted(Comparator.<ChunkPos>comparingInt(ChunkPositions::getX)
                .thenComparingInt(ChunkPositions::getZ)).toList();
    }
}
