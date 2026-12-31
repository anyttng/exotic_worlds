package com.exoticworlds.engine.seam;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.fold.WorldFolds;
import com.exoticworlds.shape.cuboid.fold.CuboidAtlas;
import com.exoticworlds.shape.cuboid.fold.CuboidFixtures;
import com.exoticworlds.shape.flat.model.FlatShape;
import com.exoticworlds.shape.flat.model.ShapeFixtures;
import com.exoticworlds.shape.flat.model.WorldLoopBounds;

import net.minecraft.core.BlockPos;
import net.minecraft.core.QuartPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

class RegionBiomeFillTest {
    private static final int Y = 64;
    private static final WorldLoopBounds BOUNDS = WorldLoopBounds.ofWidth(64);
    private static final WorldFold TORUS = WorldFolds.of(ShapeFixtures.torus(BOUNDS));
    private static final WorldFold SKEWED = WorldFolds.of(FlatShape.latticeTorus(BOUNDS, 5));
    private static final WorldFold CUBOID = CuboidFixtures.cuboidFold(CuboidAtlas.of(2, 3, 2, 0, 0));

    @Test
    void everyBlockOfATorusRegionAcrossTheSeamLandsInAPieceOnItsChunk() {
        assertEveryBlockSeated(TORUS, new BoundingBox(500, Y, 0, 520, Y, 10));
    }

    @Test
    void everyBlockOfASkewedRegionAcrossTheZSeamLandsInAPieceOnItsChunk() {
        assertEveryBlockSeated(SKEWED, new BoundingBox(0, Y, 500, 10, Y, 520));
    }

    @Test
    void everyBlockOfACuboidRegionAcrossATurnedEdgeLandsInAPieceOnItsChunk() {
        assertEveryBlockSeated(CUBOID, new BoundingBox(36, Y, -4, 43, Y, 3));
    }

    @Test
    void aTorusChunkPastTheSeamTakesOnlyThePieceThatReachesIt() {
        List<BoundingBox> pieces = RegionBiomeFill.piecesOn(TORUS, new BoundingBox(500, Y, 0, 520, Y, 10),
                new ChunkPos(-32, 0));

        assertEquals(List.of(new BoundingBox(-512, Y, 0, -504, Y, 10)), pieces);
    }

    @Test
    void eachQuartIsAnsweredByThePieceHoldingIt() {
        List<BoundingBox> pieces = List.of(new BoundingBox(0, Y, 0, 3, Y, 3), new BoundingBox(8, Y, 8, 11, Y, 11));

        assertEquals(List.of(1, 0, 0), List.of(pieceIndexAt(pieces, 8), pieceIndexAt(pieces, 0),
                pieceIndexAt(pieces, 4)));
    }

    private static void assertEveryBlockSeated(WorldFold fold, BoundingBox region) {
        for (BlockPos block : BlockPos.betweenClosed(region.minX(), Y, region.minZ(), region.maxX(), Y, region.maxZ())) {
            BlockPos physical = fold.fold(block);
            List<BoundingBox> pieces = RegionBiomeFill.piecesOn(fold, region, ChunkPos.containing(physical));
            assertTrue(pieces.stream().anyMatch(piece -> piece.isInside(physical)),
                    block.toShortString() + " folds to " + physical.toShortString() + ", in no piece of " + pieces);
        }
    }

    private static int pieceIndexAt(List<BoundingBox> pieces, int block) {
        return RegionBiomeFill.pieceIndexAt(pieces, QuartPos.fromBlock(block), QuartPos.fromBlock(Y),
                QuartPos.fromBlock(block));
    }
}
