package com.exoticworlds.core.fold;

import com.exoticworlds.core.fold.transform.DeckTransformation;
import com.exoticworlds.core.fold.transform.PackedCells;
import com.exoticworlds.core.fold.transform.SeamBoxes;
import com.exoticworlds.core.fold.transform.SeamTransform;
import com.exoticworlds.core.world.ChunkPositions;
import com.exoticworlds.core.world.CoordinateConstants;

import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public abstract class PositionFold implements WorldFold {
    private static final double BLOCK_CENTER = 0.5;
    private static final double CHUNK_CENTER_BLOCKS = CoordinateConstants.CHUNK_WIDTH_BLOCKS / 2.0;

    private final boolean isPreservingLocalIndices;

    protected PositionFold(boolean isPreservingLocalIndices) {
        this.isPreservingLocalIndices = isPreservingLocalIndices;
    }

    @Override
    public final boolean isPreservingLocalIndices() {
        return this.isPreservingLocalIndices;
    }

    protected abstract SeamTransform foldMoveOfPoint(double x, double z);

    protected abstract SeamTransform nearestMoveOfPoint(double refX, double refZ, double x, double z);

    protected abstract SeamTransform nearestMoveOfBlock(int refBlockX, int refBlockZ, int blockX, int blockZ);

    protected abstract SeamTransform nearestMoveOfChunk(int refChunkX, int refChunkZ, int chunkX, int chunkZ);

    protected SeamTransform foldMoveOfBlock(int blockX, int blockZ) {
        return foldMoveOfPoint(blockX + BLOCK_CENTER, blockZ + BLOCK_CENTER);
    }

    protected SeamTransform foldMoveOfChunk(int chunkX, int chunkZ) {
        return foldMoveOfPoint(SectionPos.sectionToBlockCoord(chunkX) + CHUNK_CENTER_BLOCKS,
                SectionPos.sectionToBlockCoord(chunkZ) + CHUNK_CENTER_BLOCKS);
    }

    protected long foldBlockCells(int blockX, int blockZ) {
        return movedBlockCells(foldMoveOfBlock(blockX, blockZ), blockX, blockZ);
    }

    protected long foldChunkCells(int chunkX, int chunkZ) {
        return movedChunkCells(foldMoveOfChunk(chunkX, chunkZ), chunkX, chunkZ);
    }

    protected long nearestBlockCells(int refBlockX, int refBlockZ, int blockX, int blockZ) {
        return movedBlockCells(nearestMoveOfBlock(refBlockX, refBlockZ, blockX, blockZ), blockX, blockZ);
    }

    protected long nearestChunkCells(int refChunkX, int refChunkZ, int chunkX, int chunkZ) {
        return movedChunkCells(nearestMoveOfChunk(refChunkX, refChunkZ, chunkX, chunkZ), chunkX, chunkZ);
    }

    protected static long movedChunkCells(SeamTransform move, int chunkX, int chunkZ) {
        if (move.isIdentity()) {
            return PackedCells.pack(chunkX, chunkZ);
        }

        int blockX = SectionPos.sectionToBlockCoord(chunkX);
        int blockZ = SectionPos.sectionToBlockCoord(chunkZ);
        return PackedCells.pack(SectionPos.blockToSectionCoord(move.applyCellX(blockX, blockZ)),
                SectionPos.blockToSectionCoord(move.applyCellZ(blockX, blockZ)));
    }

    protected static DeckTransformation carried(SeamTransform move) {
        return move.isIdentity() ? DeckTransformation.IDENTITY : new DeckTransformation(move);
    }

    private static long movedBlockCells(SeamTransform move, int blockX, int blockZ) {
        return move.isIdentity()
                ? PackedCells.pack(blockX, blockZ)
                : PackedCells.pack(move.applyCellX(blockX, blockZ), move.applyCellZ(blockX, blockZ));
    }

    private static BlockPos atCells(BlockPos pos, long cells) {
        int x = PackedCells.getX(cells);
        int z = PackedCells.getZ(cells);
        return x == pos.getX() && z == pos.getZ() ? pos : new BlockPos(x, pos.getY(), z);
    }

    private static ChunkPos atCells(ChunkPos pos, long cells) {
        int x = PackedCells.getX(cells);
        int z = PackedCells.getZ(cells);
        return x == ChunkPositions.getX(pos) && z == ChunkPositions.getZ(pos) ? pos : new ChunkPos(x, z);
    }

    @Override
    public final BlockPos fold(BlockPos pos) {
        return atCells(pos, foldBlockCells(pos.getX(), pos.getZ()));
    }

    @Override
    public ChunkPos fold(ChunkPos pos) {
        return atCells(pos, foldChunkCells(ChunkPositions.getX(pos), ChunkPositions.getZ(pos)));
    }

    @Override
    public final SectionPos fold(SectionPos pos) {
        long cells = foldChunkCells(pos.x(), pos.z());
        int x = PackedCells.getX(cells);
        int z = PackedCells.getZ(cells);
        return x == pos.x() && z == pos.z() ? pos : SectionPos.of(x, pos.y(), z);
    }

    @Override
    public final long foldBlockNode(long blockNode) {
        int x = BlockPos.getX(blockNode);
        int z = BlockPos.getZ(blockNode);
        long cells = foldBlockCells(x, z);
        if (cells == PackedCells.pack(x, z)) {
            return blockNode;
        }

        return BlockPos.asLong(PackedCells.getX(cells), BlockPos.getY(blockNode), PackedCells.getZ(cells));
    }

    @Override
    public final long foldChunkKey(long chunkKey) {
        long cells = foldChunkCells(ChunkPos.getX(chunkKey), ChunkPos.getZ(chunkKey));
        return ChunkPositions.pack(PackedCells.getX(cells), PackedCells.getZ(cells));
    }

    @Override
    public final long foldSectionNode(long sectionNode) {
        int x = SectionPos.x(sectionNode);
        int z = SectionPos.z(sectionNode);
        long cells = foldChunkCells(x, z);
        if (cells == PackedCells.pack(x, z)) {
            return sectionNode;
        }

        return SectionPos.asLong(PackedCells.getX(cells), SectionPos.y(sectionNode), PackedCells.getZ(cells));
    }

    @Override
    public Folded<Vec3> foldOriented(Vec3 pos) {
        if (this.isPreservingLocalIndices) {
            return Folded.of(fold(pos));
        }

        SeamTransform move = foldMoveOfPoint(pos.x, pos.z);
        return new Folded<>(move.apply(pos), move.getOrientation());
    }

    @Override
    public Folded<BlockPos> foldOriented(BlockPos pos) {
        if (this.isPreservingLocalIndices) {
            return Folded.of(fold(pos));
        }

        SeamTransform move = foldMoveOfBlock(pos.getX(), pos.getZ());
        return new Folded<>(move.apply(pos), move.getOrientation());
    }

    @Override
    public Folded<ChunkPos> foldOriented(ChunkPos pos) {
        if (this.isPreservingLocalIndices) {
            return Folded.of(fold(pos));
        }

        int chunkX = ChunkPositions.getX(pos);
        int chunkZ = ChunkPositions.getZ(pos);
        SeamTransform move = foldMoveOfChunk(chunkX, chunkZ);
        return new Folded<>(atCells(pos, movedChunkCells(move, chunkX, chunkZ)), move.getOrientation());
    }

    @Override
    public final BlockPos nearestCopy(BlockPos ref, BlockPos target) {
        return atCells(target, nearestBlockCells(ref.getX(), ref.getZ(), target.getX(), target.getZ()));
    }

    @Override
    public final ChunkPos nearestCopy(ChunkPos ref, ChunkPos target) {
        return atCells(target, nearestChunkCells(ChunkPositions.getX(ref), ChunkPositions.getZ(ref),
                ChunkPositions.getX(target), ChunkPositions.getZ(target)));
    }

    @Override
    public final long nearestCopyChunkKey(long refKey, long chunkKey) {
        long cells = nearestChunkCells(ChunkPos.getX(refKey), ChunkPos.getZ(refKey),
                ChunkPos.getX(chunkKey), ChunkPos.getZ(chunkKey));
        return ChunkPositions.pack(PackedCells.getX(cells), PackedCells.getZ(cells));
    }

    @Override
    public Folded<Vec3> nearestCopyOriented(Vec3 ref, Vec3 target) {
        if (this.isPreservingLocalIndices) {
            return Folded.of(nearestCopy(ref, target));
        }

        SeamTransform move = nearestMoveOfPoint(ref.x, ref.z, target.x, target.z);
        return new Folded<>(move.apply(target), move.getOrientation());
    }

    @Override
    public Folded<BlockPos> nearestCopyOriented(BlockPos ref, BlockPos target) {
        if (this.isPreservingLocalIndices) {
            return Folded.of(nearestCopy(ref, target));
        }

        SeamTransform move = nearestMoveOfBlock(ref.getX(), ref.getZ(), target.getX(), target.getZ());
        return new Folded<>(move.apply(target), move.getOrientation());
    }

    @Override
    public Folded<AABB> nearestCopyOriented(Vec3 ref, AABB box) {
        SeamTransform move = nearestMoveOfPoint(ref.x, ref.z,
                SeamBoxes.center(box.minX, box.maxX), SeamBoxes.center(box.minZ, box.maxZ));
        return new Folded<>(move.apply(box), move.getOrientation());
    }

    @Override
    public final DeckTransformation foldTransformation(Vec3 pos) {
        return carried(foldMoveOfPoint(pos.x, pos.z));
    }

    @Override
    public final DeckTransformation nearestCopyTransformation(Vec3 ref, Vec3 target) {
        return carried(nearestMoveOfPoint(ref.x, ref.z, target.x, target.z));
    }

    @Override
    public final DeckTransformation nearestCopyTransformation(BlockPos ref, BlockPos target) {
        return carried(nearestMoveOfBlock(ref.getX(), ref.getZ(), target.getX(), target.getZ()));
    }

    @Override
    public final DeckTransformation nearestCopyTransformation(ChunkPos ref, ChunkPos target) {
        return carried(nearestMoveOfChunk(ChunkPositions.getX(ref), ChunkPositions.getZ(ref),
                ChunkPositions.getX(target), ChunkPositions.getZ(target)));
    }
}
