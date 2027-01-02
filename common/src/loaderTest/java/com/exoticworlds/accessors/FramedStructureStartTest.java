package com.exoticworlds.accessors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.lang.reflect.Field;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import com.exoticworlds.shape.cuboid.fold.CuboidFixtures;
import com.exoticworlds.shape.cuboid.model.CuboidShape;
import com.exoticworlds.shape.flat.model.ShapeFixtures;
import com.exoticworlds.core.fold.transform.DeckTransformation;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.fold.WorldFolds;
import com.exoticworlds.shape.flat.model.WorldLoopBounds;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.pieces.PiecesContainer;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;

@Timeout(60)
class FramedStructureStartTest {
    private static final int WIDTH_CHUNKS = 32;
    private static final int PIECE_SPAN_BLOCKS = 15;
    private static final int PIECE_HEIGHT_BLOCKS = 1;

    private static final ChunkPos CENTER = new ChunkPos(0, 0);
    private static final ChunkPos INSIDE = new ChunkPos(2, 3);

    private static final WorldFold TORUS = WorldFolds.of(ShapeFixtures.torus(WorldLoopBounds.ofWidth(WIDTH_CHUNKS)));

    private static final String FRAME_CACHE_FIELD = "exotic_worlds$framed";
    private static final WorldFold CUBOID = CuboidFixtures.cuboidFold(new CuboidShape(32, 32, 32).atlas());
    private static final int VERTEX_CHUNK = -16;
    private static final int REFERENCE_REACH_CHUNKS = 8;

    @Test
    void everyStructureStartCarriesTheDuck() {
        assertInstanceOf(FramedStructureStart.class, validStart(INSIDE),
                "StructureStartMixin did not apply, so the duck's default method has no receiver");
    }

    @Test
    void aStartAlreadyNearestTheCenterComesBackItself() {
        StructureStart start = validStart(INSIDE);

        assertSame(start, framedToward(start, TORUS, CENTER),
                "a start needing no deck move was copied instead of handed back");
    }

    @Test
    void aStartByACuboidVertexIsCarriedByTheMoveOntoItsNearestCopy() throws ReflectiveOperationException {
        List<ChunkPos> net = netChunksAroundTheVertex();
        for (ChunkPos startPos : net) {
            for (ChunkPos center : net) {
                assertCarriedOntoTheNearestCopy(startPos, center);
            }
        }
    }

    private static void assertCarriedOntoTheNearestCopy(ChunkPos startPos, ChunkPos center)
            throws ReflectiveOperationException {
        StructureStart start = validStart(startPos);
        DeckTransformation move = CUBOID.nearestCopyTransformation(center, startPos);
        assertEquals(CUBOID.nearestCopy(center, startPos), move.apply(startPos));

        StructureStart carried = start;
        if (!move.isIdentity()) {
            carried = validStart(move.apply(startPos));
            Field cache = StructureStart.class.getDeclaredField(FRAME_CACHE_FIELD);
            cache.setAccessible(true);
            cache.set(start, new ConcurrentHashMap<>(Map.of(move, carried)));
        }

        assertSame(carried, framedToward(start, CUBOID, center), () -> "start " + startPos + " seen from " + center);
    }

    private static List<ChunkPos> netChunksAroundTheVertex() {
        return ChunkPos.rangeClosed(new ChunkPos(VERTEX_CHUNK, VERTEX_CHUNK), REFERENCE_REACH_CHUNKS)
                .filter(chunk -> !CUBOID.isOver(chunk))
                .toList();
    }

    private static StructureStart framedToward(StructureStart start, WorldFold fold, ChunkPos center) {
        WorldGenLevel unusedLevel = null;
        return ((FramedStructureStart) (Object) start).exotic_worlds$framedToward(unusedLevel, fold, center);
    }

    private static StructureStart validStart(ChunkPos pos) {
        BoundingBox box = new BoundingBox(
                pos.getMinBlockX(), 0, pos.getMinBlockZ(),
                pos.getMinBlockX() + PIECE_SPAN_BLOCKS, PIECE_HEIGHT_BLOCKS, pos.getMinBlockZ() + PIECE_SPAN_BLOCKS);
        return new StructureStart(null, pos, 0, new PiecesContainer(List.of(piece(box))));
    }

    private static StructurePiece piece(BoundingBox box) {
        StructurePieceType type = (context, tag) -> null;
        return new StructurePiece(type, 0, box) {
            @Override
            protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
            }

            @Override
            public void postProcess(WorldGenLevel level, StructureManager structureManager, ChunkGenerator generator,
                    RandomSource random, BoundingBox chunkBB, ChunkPos chunkPos, BlockPos referencePos) {
            }
        };
    }
}
