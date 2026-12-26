package com.exoticworlds.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.fold.WorldFolds;
import com.exoticworlds.core.world.WorldLoopBounds;
import com.exoticworlds.core.world.FlatShape;
import com.exoticworlds.core.option.ShapeOptions;
import com.exoticworlds.core.world.CoordinateConstants;
import com.exoticworlds.core.world.ShapeFixtures;
import com.exoticworlds.shape.feature.compactbiomes.ClimateScale;
import com.exoticworlds.shape.feature.compactbiomes.CompactBiomes;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

class ForeignFrameFoldTest {
    private static final int WORLD_CHUNKS = 32;
    private static final int PLOT_ORIGIN = 10000;
    private static final int LOG_PLOT_SIZE = 7;
    private static final int LOG_SIDE_LENGTH = 7;
    private static final int PLOT_MIN_CHUNK = PLOT_ORIGIN << LOG_PLOT_SIZE;
    private static final int PLOT_MAX_CHUNK = (PLOT_ORIGIN + (1 << LOG_SIDE_LENGTH)) << LOG_PLOT_SIZE;
    private static final int PLOT_CHUNK = PLOT_MIN_CHUNK + 64;
    private static final int PLOT_BLOCK = PLOT_CHUNK * CoordinateConstants.CHUNK_WIDTH_BLOCKS;
    private static final int SEA_LEVEL = 64;

    private static final FlatShape SHAPE = ShapeFixtures.torus(WorldLoopBounds.ofWidth(WORLD_CHUNKS));
    private static final ForeignSpan PLOT_CHUNKS = new ForeignSpan(PLOT_MIN_CHUNK, PLOT_MAX_CHUNK);
    private static final WorldFold FRAMED = WorldFolds.of(SHAPE).withForeignFrames(List.of(new ForeignFrame(PLOT_CHUNKS, PLOT_CHUNKS)));
    private static final WorldFold BARE = WorldFolds.of(SHAPE);
    private static final int LATTICE_SKEW_CHUNKS = 7;
    private static final FlatShape LATTICE_SHAPE =
            FlatShape.latticeTorus(WorldLoopBounds.ofWidth(WORLD_CHUNKS), LATTICE_SKEW_CHUNKS);
    private static final WorldFold LATTICE =
            WorldFolds.of(LATTICE_SHAPE).withForeignFrames(List.of(new ForeignFrame(PLOT_CHUNKS, PLOT_CHUNKS)));
    private static final WorldFold BARE_LATTICE = WorldFolds.of(LATTICE_SHAPE);

    private static final ChunkPos PLOT_CHUNK_POS = new ChunkPos(PLOT_CHUNK, PLOT_CHUNK);
    private static final BlockPos PLOT_BLOCK_POS = new BlockPos(PLOT_BLOCK, SEA_LEVEL, PLOT_BLOCK);
    private static final Vec3 PLOT_VEC = new Vec3(PLOT_BLOCK + 0.5, SEA_LEVEL, PLOT_BLOCK + 0.5);
    private static final BlockPos WORLD_BLOCK_POS = new BlockPos(10, SEA_LEVEL, -10);
    private static final Vec3 WORLD_VEC = new Vec3(10.5, SEA_LEVEL, -9.5);

    @Test
    void aBareFoldPullsThePlotIntoTheWorld() {
        assertNotEquals(PLOT_CHUNK_POS, BARE.fold(PLOT_CHUNK_POS));
        assertNotEquals(PLOT_BLOCK_POS, BARE.fold(PLOT_BLOCK_POS));
        assertTrue(BARE.isOver(PLOT_BLOCK_POS));
    }

    @Test
    void wholePositionFoldsHandThePlotPositionBack() {
        assertSame(PLOT_CHUNK_POS, FRAMED.fold(PLOT_CHUNK_POS));
        assertSame(PLOT_BLOCK_POS, FRAMED.fold(PLOT_BLOCK_POS));
        assertSame(PLOT_VEC, FRAMED.fold(PLOT_VEC));

        SectionPos section = SectionPos.of(PLOT_CHUNK, 4, PLOT_CHUNK);
        assertSame(section, FRAMED.fold(section));
    }

    @Test
    void packedKeysOfAPlotPositionAreUntouched() {
        long chunkKey = ChunkPos.asLong(PLOT_CHUNK, PLOT_CHUNK);
        long blockNode = BlockPos.asLong(PLOT_BLOCK, SEA_LEVEL, PLOT_BLOCK);
        long sectionNode = SectionPos.asLong(PLOT_CHUNK, 4, PLOT_CHUNK);

        assertEquals(chunkKey, FRAMED.foldChunkKey(chunkKey));
        assertEquals(blockNode, FRAMED.foldBlockNode(blockNode));
        assertEquals(sectionNode, FRAMED.foldSectionNode(sectionNode));

        assertNotEquals(chunkKey, BARE.foldChunkKey(chunkKey));
        assertNotEquals(blockNode, BARE.foldBlockNode(blockNode));
    }

    @Test
    void aPlotPositionIsNotOverTheBounds() {
        assertFalse(FRAMED.isOver(PLOT_CHUNK_POS));
        assertFalse(FRAMED.isOver(PLOT_BLOCK_POS));
        assertFalse(FRAMED.isOver(PLOT_VEC));
        assertEquals(0, FRAMED.chunkOvershoot(PLOT_CHUNK_POS));
    }

    @Test
    void nearestCopyLeavesEitherOperandInThePlotWhereItIs() {
        assertSame(PLOT_BLOCK_POS, FRAMED.nearestCopy(WORLD_BLOCK_POS, PLOT_BLOCK_POS));
        assertSame(WORLD_BLOCK_POS, FRAMED.nearestCopy(PLOT_BLOCK_POS, WORLD_BLOCK_POS));
        assertSame(PLOT_VEC, FRAMED.nearestCopy(WORLD_VEC, PLOT_VEC));
        assertSame(WORLD_VEC, FRAMED.nearestCopy(PLOT_VEC, WORLD_VEC));
        assertSame(PLOT_CHUNK_POS, FRAMED.nearestCopy(new ChunkPos(0, 0), PLOT_CHUNK_POS));

        assertNotEquals(PLOT_BLOCK_POS, BARE.nearestCopy(WORLD_BLOCK_POS, PLOT_BLOCK_POS));
    }

    @Test
    void deltaAndDistanceToThePlotAreReadRaw() {
        Vec3 delta = FRAMED.foldDelta(WORLD_VEC, PLOT_VEC);
        assertEquals(PLOT_VEC.subtract(WORLD_VEC), delta);

        double raw = WORLD_VEC.distanceToSqr(PLOT_VEC);
        assertEquals(raw, FRAMED.sqrDistanceBlocks(WORLD_VEC.x, WORLD_VEC.y, WORLD_VEC.z, PLOT_VEC.x, PLOT_VEC.y, PLOT_VEC.z), 0.0);
        assertEquals(raw, FRAMED.sqrDistanceBlocks(PLOT_VEC.x, PLOT_VEC.y, PLOT_VEC.z, WORLD_VEC.x, WORLD_VEC.y, WORLD_VEC.z), 0.0);
    }

    @Test
    void aPlotBoxIsNeitherMovedNorSplit() {
        AABB plotBox = new AABB(PLOT_BLOCK_POS).inflate(3.0);
        WorldFold.Folded<AABB> folded = FRAMED.nearestCopyOriented(WORLD_VEC, plotBox);
        assertSame(plotBox, folded.value());

        assertFalse(FRAMED.isCrossingBounds(plotBox));
        List<WorldFold.Folded<AABB>> pieces = FRAMED.split(plotBox);
        assertEquals(1, pieces.size());
        assertSame(plotBox, pieces.get(0).value());

        assertTrue(BARE.isCrossingBounds(plotBox));
    }

    @Test
    void oneLapOutStillFolds() {
        int widthChunks = WorldLoopBounds.ofWidth(WORLD_CHUNKS).getWidthChunks(Direction.Axis.X);
        ChunkPos oneLapOut = new ChunkPos(8 + widthChunks, -3);
        assertEquals(new ChunkPos(8, -3), FRAMED.fold(oneLapOut));

        BlockPos oneLapOutBlock = new BlockPos(10 + widthChunks * CoordinateConstants.CHUNK_WIDTH_BLOCKS, SEA_LEVEL, -10);
        assertEquals(WORLD_BLOCK_POS, FRAMED.fold(oneLapOutBlock));
        assertEquals(WORLD_BLOCK_POS, FRAMED.nearestCopy(WORLD_BLOCK_POS, oneLapOutBlock));
    }

    @Test
    void theMirrorImageOfThePlotBelongsToNoFrameAndFolds() {
        ChunkPos negated = new ChunkPos(-PLOT_CHUNK, -PLOT_CHUNK);
        assertEquals(BARE.fold(negated), FRAMED.fold(negated));
        assertNotEquals(negated, FRAMED.fold(negated));

        BlockPos negatedBlock = new BlockPos(-PLOT_BLOCK, SEA_LEVEL, -PLOT_BLOCK);
        assertEquals(BARE.fold(negatedBlock), FRAMED.fold(negatedBlock));
        assertTrue(FRAMED.isOver(negatedBlock));
    }

    @Test
    void theFrameHoldsPerAxis() {
        ChunkPos mixed = new ChunkPos(PLOT_CHUNK, 8 + WORLD_CHUNKS);
        assertEquals(new ChunkPos(PLOT_CHUNK, 8), FRAMED.fold(mixed));
    }

    @Test
    void theFrameEdgesAreHalfOpen() {
        assertEquals(PLOT_MIN_CHUNK, FRAMED.fold(new ChunkPos(PLOT_MIN_CHUNK, 0)).x);
        assertEquals(PLOT_MAX_CHUNK - 1, FRAMED.fold(new ChunkPos(PLOT_MAX_CHUNK - 1, 0)).x);
        assertNotEquals(PLOT_MIN_CHUNK - 1, FRAMED.fold(new ChunkPos(PLOT_MIN_CHUNK - 1, 0)).x);
        assertNotEquals(PLOT_MAX_CHUNK, FRAMED.fold(new ChunkPos(PLOT_MAX_CHUNK, 0)).x);
    }

    @Test
    void framesLeaveTheWorldsOwnBoundsAlone() {
        assertEquals(BARE.getBounds(), FRAMED.getBounds());
        assertTrue(FRAMED.isWrapped());
        assertEquals(BARE.getMaxViewDistanceChunks(), FRAMED.getMaxViewDistanceChunks());
    }

    @Test
    void aFramedFoldHandsBackTheWorldsOptions() {
        ShapeOptions options = ShapeOptions.DEFAULT.with(CompactBiomes.FEATURE.getOption(), ClimateScale.OFF);
        List<ForeignFrame> frames = List.of(new ForeignFrame(PLOT_CHUNKS, PLOT_CHUNKS));
        assertSame(options, WorldFolds.of(SHAPE, options).withForeignFrames(frames).getOptions());
        assertSame(options, WorldFolds.of(LATTICE_SHAPE, options).withForeignFrames(frames).getOptions());
    }

    @Test
    void aBareLatticePullsThePlotIntoTheWorld() {
        assertNotEquals(PLOT_CHUNK_POS, BARE_LATTICE.fold(PLOT_CHUNK_POS));
        assertNotEquals(PLOT_BLOCK_POS, BARE_LATTICE.fold(PLOT_BLOCK_POS));
        assertTrue(BARE_LATTICE.isOver(PLOT_BLOCK_POS));
    }

    @Test
    void theLatticeFoldHandsThePlotPositionBack() {
        assertFalse(LATTICE.isDecomposedPerAxis());
        assertSame(PLOT_CHUNK_POS, LATTICE.fold(PLOT_CHUNK_POS));
        assertSame(PLOT_BLOCK_POS, LATTICE.fold(PLOT_BLOCK_POS));
        assertSame(PLOT_VEC, LATTICE.fold(PLOT_VEC));
        assertSame(PLOT_BLOCK_POS, LATTICE.foldOriented(PLOT_BLOCK_POS).value());
        assertTrue(LATTICE.foldTransformation(PLOT_VEC).isIdentity());

        SectionPos section = SectionPos.of(PLOT_CHUNK, 4, PLOT_CHUNK);
        assertSame(section, LATTICE.fold(section));

        long chunkKey = ChunkPos.asLong(PLOT_CHUNK, PLOT_CHUNK);
        long blockNode = BlockPos.asLong(PLOT_BLOCK, SEA_LEVEL, PLOT_BLOCK);
        assertEquals(chunkKey, LATTICE.foldChunkKey(chunkKey));
        assertEquals(blockNode, LATTICE.foldBlockNode(blockNode));
    }

    @Test
    void aPlotPositionIsNotOverTheLatticeBounds() {
        assertFalse(LATTICE.isOver(PLOT_CHUNK_POS));
        assertFalse(LATTICE.isOver(PLOT_BLOCK_POS));
        assertFalse(LATTICE.isOver(PLOT_VEC));
        assertEquals(0, LATTICE.chunkOvershoot(PLOT_CHUNK_POS));
    }

    @Test
    void theLatticeNearestCopyLeavesEitherOperandInThePlotWhereItIs() {
        assertSame(PLOT_BLOCK_POS, LATTICE.nearestCopy(WORLD_BLOCK_POS, PLOT_BLOCK_POS));
        assertSame(WORLD_BLOCK_POS, LATTICE.nearestCopy(PLOT_BLOCK_POS, WORLD_BLOCK_POS));
        assertSame(PLOT_VEC, LATTICE.nearestCopy(WORLD_VEC, PLOT_VEC));
        assertSame(WORLD_VEC, LATTICE.nearestCopy(PLOT_VEC, WORLD_VEC));
        assertSame(PLOT_CHUNK_POS, LATTICE.nearestCopy(new ChunkPos(0, 0), PLOT_CHUNK_POS));
        assertTrue(LATTICE.nearestCopyTransformation(WORLD_VEC, PLOT_VEC).isIdentity());
        assertTrue(LATTICE.nearestCopyTransformation(PLOT_BLOCK_POS, WORLD_BLOCK_POS).isIdentity());

        assertNotEquals(PLOT_BLOCK_POS, BARE_LATTICE.nearestCopy(WORLD_BLOCK_POS, PLOT_BLOCK_POS));
    }

    @Test
    void theLatticeReadsDeltaAndDistanceToThePlotRaw() {
        assertEquals(PLOT_VEC.subtract(WORLD_VEC), LATTICE.foldDelta(WORLD_VEC, PLOT_VEC));

        double raw = WORLD_VEC.distanceToSqr(PLOT_VEC);
        assertEquals(raw, LATTICE.sqrDistanceBlocks(WORLD_VEC.x, WORLD_VEC.y, WORLD_VEC.z, PLOT_VEC.x, PLOT_VEC.y, PLOT_VEC.z), 0.0);
        assertEquals(raw, LATTICE.sqrDistanceBlocks(PLOT_VEC.x, PLOT_VEC.y, PLOT_VEC.z, WORLD_VEC.x, WORLD_VEC.y, WORLD_VEC.z), 0.0);
    }

    @Test
    void aPlotBoxIsNeitherMovedNorSplitOnTheLattice() {
        AABB plotBox = new AABB(PLOT_BLOCK_POS).inflate(3.0);
        assertSame(plotBox, LATTICE.nearestCopyOriented(WORLD_VEC, plotBox).value());
        assertFalse(LATTICE.isCrossingBounds(plotBox));
        List<WorldFold.Folded<AABB>> pieces = LATTICE.split(plotBox);
        assertEquals(1, pieces.size());
        assertSame(plotBox, pieces.get(0).value());

        BoundingBox plotRegion = BoundingBox.fromCorners(PLOT_BLOCK_POS, PLOT_BLOCK_POS.offset(5, 5, 5));
        assertFalse(LATTICE.isCrossingBounds(plotRegion));
        assertEquals(1, LATTICE.split(plotRegion).size());
        assertEquals(FRAMED.copiesTouching(plotRegion), LATTICE.copiesTouching(plotRegion));
        assertFalse(LATTICE.isFoldedOntoItself(plotRegion));

        assertTrue(BARE_LATTICE.isCrossingBounds(plotBox));
    }

    @Test
    void theLatticeDomainsNameTheFrame() {
        assertTrue(LATTICE.getBlockLattice().getX().isForeign(PLOT_BLOCK));
        assertTrue(LATTICE.getBlockLattice().getZ().isForeign(PLOT_BLOCK));
        assertTrue(LATTICE.getChunkLattice().getX().isForeign(PLOT_CHUNK));
        assertTrue(LATTICE.getChunkLattice().getZ().isForeign(PLOT_CHUNK));
        assertFalse(LATTICE.getBlockLattice().getX().isForeign(WORLD_BLOCK_POS.getX()));
    }

    @Test
    void oneLatticeStepOutStillFolds() {
        int widthBlocks = WORLD_CHUNKS * CoordinateConstants.CHUNK_WIDTH_BLOCKS;
        int skewBlocks = LATTICE_SKEW_CHUNKS * CoordinateConstants.CHUNK_WIDTH_BLOCKS;
        BlockPos oneStepOut = WORLD_BLOCK_POS.offset(skewBlocks, 0, widthBlocks);
        assertEquals(WORLD_BLOCK_POS, LATTICE.fold(oneStepOut));
        assertEquals(WORLD_BLOCK_POS, LATTICE.nearestCopy(WORLD_BLOCK_POS, oneStepOut));

        BlockPos negatedBlock = new BlockPos(-PLOT_BLOCK, SEA_LEVEL, -PLOT_BLOCK);
        assertEquals(BARE_LATTICE.fold(negatedBlock), LATTICE.fold(negatedBlock));
        assertTrue(LATTICE.isOver(negatedBlock));
    }

    @Test
    void theLatticeNearestChunkKeyLeavesEitherOperandInThePlotWhereItIs() {
        long plotKey = PLOT_CHUNK_POS.toLong();
        long worldKey = ChunkPos.asLong(8, -3);
        assertEquals(plotKey, LATTICE.nearestCopyChunkKey(worldKey, plotKey));
        assertEquals(worldKey, LATTICE.nearestCopyChunkKey(plotKey, worldKey));
        assertEquals(FRAMED.nearestCopyChunkKey(worldKey, plotKey), LATTICE.nearestCopyChunkKey(worldKey, plotKey));

        assertNotEquals(plotKey, BARE_LATTICE.nearestCopyChunkKey(worldKey, plotKey));
    }

    @Test
    void theLatticeReadsTheChunkDistanceToThePlotRaw() {
        ChunkPos world = new ChunkPos(8, -3);
        int raw = squared(PLOT_CHUNK - world.x) + squared(PLOT_CHUNK - world.z);
        assertEquals(raw, LATTICE.sqrDistanceChunks(world, PLOT_CHUNK_POS));
        assertEquals(raw, LATTICE.sqrDistanceChunks(PLOT_CHUNK_POS, world));
        assertEquals(FRAMED.sqrDistanceChunks(world, PLOT_CHUNK_POS), LATTICE.sqrDistanceChunks(world, PLOT_CHUNK_POS));
    }

    @Test
    void theLatticeNearestBlockNodeLeavesThePlotWhereItIs() {
        long plotNode = PLOT_BLOCK_POS.asLong();
        long worldNode = WORLD_BLOCK_POS.asLong();
        assertEquals(plotNode, LATTICE.nearestCopyBlockNode(worldNode, plotNode));
        assertEquals(worldNode, LATTICE.nearestCopyBlockNode(plotNode, worldNode));
    }

    @Test
    void aPlotChunkIsItsOwnOnlyCopy() {
        assertTrue(LATTICE.deckTransformation(PLOT_CHUNK_POS, PLOT_CHUNK_POS).isIdentity());
        assertSame(PLOT_BLOCK_POS, LATTICE.reseat(PLOT_BLOCK_POS, PLOT_CHUNK_POS));
        assertSame(PLOT_BLOCK_POS, FRAMED.reseat(PLOT_BLOCK_POS, PLOT_CHUNK_POS));

        ChunkPos plainLap = new ChunkPos(PLOT_CHUNK + WORLD_CHUNKS, PLOT_CHUNK);
        assertThrows(IllegalArgumentException.class, () -> FRAMED.deckTransformation(PLOT_CHUNK_POS, plainLap));
        assertThrows(IllegalArgumentException.class, () -> FRAMED.reseat(PLOT_BLOCK_POS, plainLap));
        assertFalse(BARE.deckTransformation(PLOT_CHUNK_POS, plainLap).isIdentity());

        ChunkPos latticeStep = new ChunkPos(PLOT_CHUNK + LATTICE_SKEW_CHUNKS, PLOT_CHUNK + WORLD_CHUNKS);
        assertThrows(IllegalArgumentException.class, () -> LATTICE.deckTransformation(PLOT_CHUNK_POS, latticeStep));
        assertThrows(IllegalArgumentException.class, () -> LATTICE.reseat(PLOT_BLOCK_POS, latticeStep));
        assertFalse(BARE_LATTICE.deckTransformation(PLOT_CHUNK_POS, latticeStep).isIdentity());
    }

    private static int squared(int value) {
        return value * value;
    }

    @Test
    void aPositionForeignOnOneAxisPassesWholeOnTheLattice() {
        ChunkPos mixed = new ChunkPos(PLOT_CHUNK, 8 + WORLD_CHUNKS);
        assertSame(mixed, LATTICE.fold(mixed));
        assertFalse(LATTICE.isOver(mixed));
    }
}
