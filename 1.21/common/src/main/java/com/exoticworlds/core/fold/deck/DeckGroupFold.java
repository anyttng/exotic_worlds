package com.exoticworlds.core.fold.deck;

import java.util.ArrayList;
import java.util.List;

import org.jspecify.annotations.Nullable;

import com.exoticworlds.core.ForeignFrame;
import com.exoticworlds.core.ForeignSpan;
import com.exoticworlds.core.fold.DeckTransformation;
import com.exoticworlds.core.fold.FoldSlot;
import com.exoticworlds.core.fold.LatticeCopies;
import com.exoticworlds.core.fold.PeriodicFold;
import com.exoticworlds.core.fold.SeamBoxes;
import com.exoticworlds.core.fold.SeamTransform;
import com.exoticworlds.core.fold.TranslationLattice;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.fold.WrapDomain;
import com.exoticworlds.core.fold.cuboid.CuboidAtlas;
import com.exoticworlds.core.option.ShapeOptions;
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

public final class DeckGroupFold implements PeriodicFold {
    private final FlatShape shape;

    private final DeckGroupLattice blocks;

    private final DeckGroupLattice chunks;

    private final @Nullable TranslationLattice blockLattice;

    private final @Nullable TranslationLattice chunkLattice;

    private final boolean isWrapped;

    private final ShapeOptions options;

    private final FoldSlot slot = new FoldSlot();

    public DeckGroupFold(FlatShape shape, ShapeOptions options) {
        this(shape, List.of(), options);
    }

    public DeckGroupFold(FlatShape shape, List<ForeignFrame> foreignFrames, ShapeOptions options) {
        this.shape = shape;
        boolean isXLooped = shape.bounds().x() instanceof AxisBounds.Looped;
        boolean isZLooped = shape.bounds().z() instanceof AxisBounds.Looped;
        this.isWrapped = isXLooped || isZLooped;
        this.options = options;
        this.chunks = latticeOf(shape, foreignFrames, 1);
        this.blocks = latticeOf(shape, foreignFrames, CoordinateConstants.CHUNK_WIDTH_BLOCKS);
        this.chunkLattice = this.chunks.translations;
        this.blockLattice = this.blocks.translations;
    }

    private static DeckGroupLattice latticeOf(FlatShape getShape, List<ForeignFrame> foreignFrames, int unit) {
        return new DeckGroupLattice(getShape, spans(foreignFrames, Direction.Axis.X, unit),
                spans(foreignFrames, Direction.Axis.Z, unit), unit);
    }

    private static List<ForeignSpan> spans(List<ForeignFrame> foreignFrames, Direction.Axis axis, int unit) {
        return foreignFrames.stream().map(frame -> frame.getChunks(axis).scaled(unit)).toList();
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

    @Override
    public boolean isDecomposedPerAxis() {
        return this.shape.isDecomposedPerAxis();
    }

    @Override
    public boolean isPreservingLocalIndices() {
        return this.shape.isPreservingLocalIndices();
    }

    @Override
    public ShapeOptions getOptions() {
        return this.options;
    }

    @Override
    public WorldFold withForeignFrames(List<ForeignFrame> foreignFrames) {
        return foreignFrames.isEmpty() ? this : new DeckGroupFold(this.shape, foreignFrames, this.options);
    }

    @Override
    public FoldSlot getSlot() {
        return this.slot;
    }

    @Override
    public WrapDomain getBlockDomain(Direction.Axis axis) {
        return perAxisDomain(this.blocks, axis);
    }

    @Override
    public WrapDomain getChunkDomain(Direction.Axis axis) {
        return perAxisDomain(this.chunks, axis);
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
        return this.chunks.isOver(pos.x, pos.z);
    }

    @Override
    public int chunkOvershoot(ChunkPos pos) {
        return this.chunks.overshoot(pos.x, pos.z);
    }

    @Override
    public int getMaxViewDistanceChunks() {
        return this.shape.bounds().getMaxViewDistanceChunks();
    }

    private WrapDomain perAxisDomain(DeckGroupLattice lattice, Direction.Axis axis) {
        if (!isDecomposedPerAxis()) {
            throw new IllegalStateException(this.shape.getIdentification() + " does not decompose per axis");
        }

        return axisDomain(lattice, axis);
    }

    private static WrapDomain axisDomain(DeckGroupLattice lattice, Direction.Axis axis) {
        return switch (axis) {
            case X -> lattice.x;
            case Z -> lattice.z;
            case Y -> throw new IllegalArgumentException("The fold contract carries no Y axis");
        };
    }

    @Override
    public TranslationLattice getBlockLattice() {
        return translationLattice(this.blockLattice);
    }

    @Override
    public TranslationLattice getChunkLattice() {
        return translationLattice(this.chunkLattice);
    }

    @Override
    public boolean isForeignBlock(Direction.Axis axis, double blockCoord) {
        return axisDomain(this.blocks, axis).isForeign(blockCoord);
    }

    @Override
    public boolean isMeetingForeignBlocks(Direction.Axis axis, double fromBlock, double toBlock) {
        return axisDomain(this.blocks, axis).isMeetingForeign(fromBlock, toBlock);
    }

    @Override
    public boolean isForeignChunk(Direction.Axis axis, int chunkCoord) {
        return axisDomain(this.chunks, axis).isForeign(chunkCoord);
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
    public BlockPos fold(BlockPos pos) {
        DeckGroupLaps laps = this.blocks.laps;
        if (laps.isUnmoved(pos.getX(), pos.getZ())) {
            return pos;
        }

        long folded = laps.foldCells(pos.getX(), pos.getZ());
        return new BlockPos(DeckGroupLaps.cellX(folded), pos.getY(), DeckGroupLaps.cellZ(folded));
    }

    @Override
    public ChunkPos fold(ChunkPos pos) {
        DeckGroupLaps laps = this.chunks.laps;
        if (laps.isUnmoved(pos.x, pos.z)) {
            return pos;
        }

        long folded = laps.foldCells(pos.x, pos.z);
        return new ChunkPos(DeckGroupLaps.cellX(folded), DeckGroupLaps.cellZ(folded));
    }

    @Override
    public SectionPos fold(SectionPos pos) {
        DeckGroupLaps laps = this.chunks.laps;
        if (laps.isUnmoved(pos.x(), pos.z())) {
            return pos;
        }

        long folded = laps.foldCells(pos.x(), pos.z());
        return SectionPos.of(DeckGroupLaps.cellX(folded), pos.y(), DeckGroupLaps.cellZ(folded));
    }

    @Override
    public long foldBlockNode(long blockNode) {
        int x = BlockPos.getX(blockNode);
        int z = BlockPos.getZ(blockNode);
        DeckGroupLaps laps = this.blocks.laps;
        if (laps.isUnmoved(x, z)) {
            return blockNode;
        }

        long folded = laps.foldCells(x, z);
        return BlockPos.asLong(DeckGroupLaps.cellX(folded), BlockPos.getY(blockNode), DeckGroupLaps.cellZ(folded));
    }

    @Override
    public long foldChunkKey(long chunkKey) {
        int x = ChunkPos.getX(chunkKey);
        int z = ChunkPos.getZ(chunkKey);
        DeckGroupLaps laps = this.chunks.laps;
        if (laps.isUnmoved(x, z)) {
            return chunkKey;
        }

        long folded = laps.foldCells(x, z);
        return ChunkPos.asLong(DeckGroupLaps.cellX(folded), DeckGroupLaps.cellZ(folded));
    }

    @Override
    public long foldSectionNode(long sectionNode) {
        int x = SectionPos.x(sectionNode);
        int z = SectionPos.z(sectionNode);
        DeckGroupLaps laps = this.chunks.laps;
        if (laps.isUnmoved(x, z)) {
            return sectionNode;
        }

        long folded = laps.foldCells(x, z);
        return SectionPos.asLong(DeckGroupLaps.cellX(folded), SectionPos.y(sectionNode), DeckGroupLaps.cellZ(folded));
    }

    @Override
    public Folded<Vec3> foldOriented(Vec3 pos) {
        SeamTransform applied = this.blocks.foldMoveOfCoord(pos.x, pos.z);
        return new Folded<>(applied.apply(pos), applied.getOrientation());
    }

    @Override
    public Folded<BlockPos> foldOriented(BlockPos pos) {
        SeamTransform applied = this.blocks.foldMoveOfCell(pos.getX(), pos.getZ());
        return new Folded<>(applied.apply(pos), applied.getOrientation());
    }

    @Override
    public Folded<ChunkPos> foldOriented(ChunkPos pos) {
        SeamTransform applied = this.chunks.foldMoveOfCell(pos.x, pos.z);
        return new Folded<>(applied.apply(pos), applied.getOrientation());
    }

    @Override
    public Vec3 nearestCopy(Vec3 ref, Vec3 target) {
        return this.blocks.nearestMoveOfCoord(ref.x, ref.z, target.x, target.z).apply(target);
    }

    @Override
    public BlockPos nearestCopy(BlockPos ref, BlockPos target) {
        return this.blocks.nearestMoveOfCell(ref.getX(), ref.getZ(), target.getX(), target.getZ()).apply(target);
    }

    @Override
    public ChunkPos nearestCopy(ChunkPos ref, ChunkPos target) {
        return this.chunks.nearestMoveOfCell(ref.x, ref.z, target.x, target.z).apply(target);
    }

    @Override
    public long nearestCopyChunkKey(long refKey, long chunkKey) {
        int x = ChunkPos.getX(chunkKey);
        int z = ChunkPos.getZ(chunkKey);
        SeamTransform move = this.chunks.nearestMoveOfCell(ChunkPos.getX(refKey), ChunkPos.getZ(refKey), x, z);
        return move.isIdentity() ? chunkKey : ChunkPos.asLong(move.applyCellX(x, z), move.applyCellZ(x, z));
    }

    @Override
    public long nearestCopyBlockNode(long refNode, long blockNode) {
        int x = BlockPos.getX(blockNode);
        int z = BlockPos.getZ(blockNode);
        SeamTransform move = this.blocks.nearestMoveOfCell(BlockPos.getX(refNode), BlockPos.getZ(refNode), x, z);
        return move.isIdentity()
                ? blockNode
                : BlockPos.asLong(move.applyCellX(x, z), BlockPos.getY(blockNode), move.applyCellZ(x, z));
    }

    @Override
    public Folded<Vec3> nearestCopyOriented(Vec3 ref, Vec3 target) {
        SeamTransform move = this.blocks.nearestMoveOfCoord(ref.x, ref.z, target.x, target.z);
        return new Folded<>(move.apply(target), move.getOrientation());
    }

    @Override
    public Folded<BlockPos> nearestCopyOriented(BlockPos ref, BlockPos target) {
        SeamTransform move = this.blocks.nearestMoveOfCell(ref.getX(), ref.getZ(), target.getX(), target.getZ());
        return new Folded<>(move.apply(target), move.getOrientation());
    }

    @Override
    public DeckTransformation foldTransformation(Vec3 pos) {
        SeamTransform applied = this.blocks.foldMoveOfCoord(pos.x, pos.z);
        return applied.isIdentity() ? DeckTransformation.IDENTITY : new DeckTransformation(applied);
    }

    @Override
    public DeckTransformation nearestCopyTransformation(Vec3 ref, Vec3 target) {
        return carried(this.blocks.nearestMoveOfCoord(ref.x, ref.z, target.x, target.z));
    }

    @Override
    public DeckTransformation nearestCopyTransformation(BlockPos ref, BlockPos target) {
        return carried(this.blocks.nearestMoveOfCell(ref.getX(), ref.getZ(), target.getX(), target.getZ()));
    }

    private static DeckTransformation carried(SeamTransform move) {
        return move.isIdentity() ? DeckTransformation.IDENTITY : new DeckTransformation(move);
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
    public BlockPos reseat(BlockPos pos, ChunkPos copy) {
        return deckTransformation(new ChunkPos(pos), copy).apply(pos);
    }

    @Override
    public double sqrDistanceBlocks(double xFrom, double yFrom, double zFrom, double xTo, double yTo, double zTo) {
        double dy = yTo - yFrom;
        return this.blocks.nearestCoordsSqrDistance(xFrom, zFrom, xTo, zTo) + dy * dy;
    }

    @Override
    public int sqrDistanceChunks(ChunkPos from, ChunkPos to) {
        return (int) this.chunks.nearestCellsSqrDistance(from.x, from.z, to.x, to.z);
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

    @Override
    public Folded<AABB> nearestCopyOriented(Vec3 ref, AABB box) {
        SeamTransform move = this.blocks.nearestMoveOfCoord(ref.x, ref.z,
                SeamBoxes.center(box.minX, box.maxX), SeamBoxes.center(box.minZ, box.maxZ));
        return move.isIdentity() ? Folded.of(box) : new Folded<>(move.apply(box), move.getOrientation());
    }

    private static boolean areIntersectingHorizontally(BoundingBox first, BoundingBox second) {
        return DeckGroupRegions.isMeeting(first.minX(), first.maxX(), second.minX(), second.maxX())
                && DeckGroupRegions.isMeeting(first.minZ(), first.maxZ(), second.minZ(), second.maxZ());
    }
}
