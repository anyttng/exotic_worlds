package com.exoticworlds.core.fold.deck;

import java.util.ArrayList;
import java.util.List;

import org.jspecify.annotations.Nullable;

import com.exoticworlds.core.fold.DeckTransformation;
import com.exoticworlds.core.fold.FoldSlot;
import com.exoticworlds.core.fold.LatticeCopies;
import com.exoticworlds.core.fold.PackedCells;
import com.exoticworlds.core.fold.PeriodicFold;
import com.exoticworlds.core.fold.PositionFold;
import com.exoticworlds.core.fold.SeamTransform;
import com.exoticworlds.core.fold.TranslationLattice;
import com.exoticworlds.core.fold.cuboid.CuboidAtlas;
import com.exoticworlds.core.option.ShapeOptions;
import com.exoticworlds.core.world.ChunkPositions;
import com.exoticworlds.core.world.CoordinateConstants;
import com.exoticworlds.core.world.FlatShape;
import com.exoticworlds.core.world.WorldLoopBounds.AxisBounds;
import com.exoticworlds.core.world.WorldLoopBounds;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class DeckGroupFold extends PositionFold implements PeriodicFold {
    private final FlatShape shape;

    private final DeckGroupLattice blocks;

    private final DeckGroupLattice chunks;

    private final @Nullable TranslationLattice blockLattice;

    private final @Nullable TranslationLattice chunkLattice;

    private final boolean isWrapped;

    private final ShapeOptions options;

    private final FoldSlot slot = new FoldSlot();

    public DeckGroupFold(FlatShape shape, ShapeOptions options) {
        this(shape, options, new DeckGroupLattice(shape, CoordinateConstants.CHUNK_WIDTH_BLOCKS),
                new DeckGroupLattice(shape, 1));
    }

    DeckGroupFold(FlatShape shape, ShapeOptions options, DeckGroupLattice blocks, DeckGroupLattice chunks) {
        super(shape.isPreservingLocalIndices());
        this.shape = shape;
        boolean isXLooped = shape.bounds().x() instanceof AxisBounds.Looped;
        boolean isZLooped = shape.bounds().z() instanceof AxisBounds.Looped;
        this.isWrapped = isXLooped || isZLooped;
        this.options = options;
        this.chunks = chunks;
        this.blocks = blocks;
        this.chunkLattice = this.chunks.translations;
        this.blockLattice = this.blocks.translations;
    }

    public FlatShape getShape() {
        return this.shape;
    }

    @Override
    public WorldLoopBounds getBounds() {
        return this.shape.bounds();
    }

    @Override
    public boolean isWrapped() {
        return this.isWrapped;
    }

    // mc/26.3: Map Frontiers reads a period through it, up to this line.
    @Override
    public boolean isDecomposedPerAxis() {
        return this.shape.isDecomposedPerAxis();
    }

    @Override
    public ShapeOptions getOptions() {
        return this.options;
    }

    @Override
    public FoldSlot getSlot() {
        return this.slot;
    }

    @Override
    public boolean isOver(Vec3 pos) {
        return this.blocks.isOver(pos.x, pos.z);
    }

    @Override
    public boolean isOver(BlockPos pos) {
        return this.blocks.isOver(pos.getX(), pos.getZ());
    }

    @Override
    public boolean isOver(ChunkPos pos) {
        return this.chunks.isOver(ChunkPositions.getX(pos), ChunkPositions.getZ(pos));
    }

    @Override
    public int chunkOvershoot(ChunkPos pos) {
        return this.chunks.overshoot(ChunkPositions.getX(pos), ChunkPositions.getZ(pos));
    }

    @Override
    public int getMaxViewDistanceChunks() {
        return this.shape.bounds().getMaxViewDistanceChunks();
    }

    @Override
    public TranslationLattice getBlockLattice() {
        return translationLattice(this.blockLattice);
    }

    @Override
    public TranslationLattice getChunkLattice() {
        return translationLattice(this.chunkLattice);
    }

    private TranslationLattice translationLattice(@Nullable TranslationLattice lattice) {
        if (lattice == null) {
            throw new IllegalStateException(this.shape.getIdentification() + " is not a translation lattice");
        }

        return lattice;
    }

    @Override
    public Vec3 fold(Vec3 pos) {
        DeckGroupLaps laps = this.blocks.laps;
        long folded = laps.ofCoords(pos.x, pos.z);
        return folded == DeckGroupLaps.NONE
                ? pos
                : new Vec3(laps.foldX(folded, pos.x), pos.y, laps.foldZ(folded, pos.z));
    }

    @Override
    public Vec3 nearestCopy(Vec3 ref, Vec3 target) {
        return this.blocks.nearestMoveOfCoord(ref.x, ref.z, target.x, target.z).apply(target);
    }

    @Override
    protected SeamTransform foldMoveOfPoint(double x, double z) {
        return this.blocks.foldMoveOfCoord(x, z);
    }

    @Override
    protected SeamTransform nearestMoveOfPoint(double refX, double refZ, double x, double z) {
        return this.blocks.nearestMoveOfCoord(refX, refZ, x, z);
    }

    @Override
    protected SeamTransform nearestMoveOfBlock(int refBlockX, int refBlockZ, int blockX, int blockZ) {
        return this.blocks.nearestMoveOfCell(refBlockX, refBlockZ, blockX, blockZ);
    }

    @Override
    protected SeamTransform nearestMoveOfChunk(int refChunkX, int refChunkZ, int chunkX, int chunkZ) {
        SeamTransform move = this.chunks.nearestMoveOfCell(refChunkX, refChunkZ, chunkX, chunkZ);
        return move.isIdentity()
                ? move
                : new SeamTransform(move.xSign(), move.zSign(),
                        SectionPos.sectionToBlockCoord(move.xShift()), SectionPos.sectionToBlockCoord(move.zShift()));
    }

    @Override
    protected long foldBlockCells(int blockX, int blockZ) {
        return foldCells(this.blocks.laps, blockX, blockZ);
    }

    @Override
    protected long foldChunkCells(int chunkX, int chunkZ) {
        return foldCells(this.chunks.laps, chunkX, chunkZ);
    }

    private static long foldCells(DeckGroupLaps laps, int cellX, int cellZ) {
        return laps.isUnmoved(cellX, cellZ) ? PackedCells.pack(cellX, cellZ) : laps.foldCells(cellX, cellZ);
    }

    @Override
    protected long nearestChunkCells(int refChunkX, int refChunkZ, int chunkX, int chunkZ) {
        SeamTransform move = this.chunks.nearestMoveOfCell(refChunkX, refChunkZ, chunkX, chunkZ);
        return PackedCells.pack(move.applyCellX(chunkX, chunkZ), move.applyCellZ(chunkX, chunkZ));
    }

    @Override
    public DeckTransformation deckTransformation(ChunkPos chunk, ChunkPos copy) {
        if (chunk.equals(copy)) {
            return DeckTransformation.IDENTITY;
        }

        DeckTransformation carried = new DeckTransformation(this.blocks.between(
                chunk.getMinBlockX(), chunk.getMinBlockZ(), copy.getMinBlockX(), copy.getMinBlockZ()));
        if (!carried.apply(chunk).equals(copy)) {
            throw new IllegalArgumentException(copy + " is not a copy of " + chunk + " in " + this.shape);
        }

        return carried;
    }

    @Override
    public double sqrDistanceBlocks(double xFrom, double yFrom, double zFrom, double xTo, double yTo, double zTo) {
        double dy = yTo - yFrom;
        return this.blocks.nearestCoordsSqrDistance(xFrom, zFrom, xTo, zTo) + dy * dy;
    }

    @Override
    public int sqrDistanceChunks(ChunkPos from, ChunkPos to) {
        return (int) this.chunks.nearestCellsSqrDistance(ChunkPositions.getX(from), ChunkPositions.getZ(from),
                ChunkPositions.getX(to), ChunkPositions.getZ(to));
    }

    @Override
    public boolean isCrossingBounds(AABB box) {
        return this.blocks.isCrossingBounds(box);
    }

    @Override
    public boolean isCrossingBounds(BoundingBox region) {
        return this.blocks.isCrossingBounds(region);
    }

    @Override
    public List<Folded<AABB>> split(AABB box) {
        if (!isCrossingBounds(box)) {
            return List.of(Folded.of(box));
        }

        List<DeckGroupRegions.CoordPiece> reduced = this.blocks.regions.splitCoords(box);
        List<Folded<AABB>> pieces = new ArrayList<>(reduced.size());
        for (DeckGroupRegions.CoordPiece piece : reduced) {
            pieces.add(new Folded<>(piece.box(), piece.applied().getOrientation()));
        }

        return pieces;
    }

    @Override
    public List<Folded<BoundingBox>> split(BoundingBox region) {
        if (!isCrossingBounds(region)) {
            return List.of(Folded.of(region));
        }

        List<DeckGroupRegions.CellPiece> reduced = this.blocks.regions.splitCells(region);
        List<Folded<BoundingBox>> pieces = new ArrayList<>(reduced.size());
        for (DeckGroupRegions.CellPiece piece : reduced) {
            pieces.add(new Folded<>(piece.box(), piece.applied().getOrientation()));
        }

        return pieces;
    }

    @Override
    public boolean areRegionsOverlapping(BoundingBox first, BoundingBox second) {
        if (first.minY() > second.maxY() || second.minY() > first.maxY()) {
            return false;
        }

        for (Folded<BoundingBox> firstPiece : split(first)) {
            for (Folded<BoundingBox> secondPiece : split(second)) {
                if (areIntersectingHorizontally(firstPiece.value(), secondPiece.value())) {
                    return true;
                }
            }
        }

        return false;
    }

    @Override
    public List<DeckTransformation> copiesTouching(BoundingBox region, int reachLaps) {
        if (reachLaps < 0) {
            throw new IllegalArgumentException("A copy reach is never negative, got " + reachLaps);
        }

        return this.blocks.regions.copiesTouching(region.minX(), region.maxX(), region.minZ(), region.maxZ(),
                reachLaps);
    }

    @Override
    public boolean isFoldedOntoItself(BoundingBox region) {
        return this.blocks.regions.isFoldedOntoItself(region);
    }

    @Override
    public int stepsToCoverTheWorld(int step) {
        return Math.max(this.blocks.x.stepsToCoverTheWorld(step), this.blocks.z.stepsToCoverTheWorld(step));
    }

    @Override
    public List<ChunkPos> copiesInReach(ChunkPos ref, ChunkPos target, int reachChunks) {
        return LatticeCopies.inReach(getChunkLattice(), ref, nearestCopy(ref, target), reachChunks);
    }

    @Override
    public boolean canFitInHalfBlocks(Direction.Axis axis, double spanBlocks) {
        return getBlockLattice().getAxis(axis).canFitInHalf(spanBlocks);
    }

    @Override
    public boolean canFitInHalfChunks(Direction.Axis axis, double spanChunks) {
        return getChunkLattice().getAxis(axis).canFitInHalf(spanChunks);
    }

    @Override
    public @Nullable CuboidAtlas getCuboidAtlas() {
        return null;
    }

    private static boolean areIntersectingHorizontally(BoundingBox first, BoundingBox second) {
        return DeckGroupRegions.isMeeting(first.minX(), first.maxX(), second.minX(), second.maxX())
                && DeckGroupRegions.isMeeting(first.minZ(), first.maxZ(), second.minZ(), second.maxZ());
    }
}
