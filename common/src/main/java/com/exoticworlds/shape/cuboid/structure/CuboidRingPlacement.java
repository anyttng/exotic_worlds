package com.exoticworlds.shape.cuboid.structure;

import java.util.function.UnaryOperator;

import com.exoticworlds.core.fold.cuboid.CuboidFold;
import com.exoticworlds.core.world.ChunkPositions;
import com.exoticworlds.engine.gen.structure.RingPositions;
import com.exoticworlds.engine.mechanics.RingPlacement;
import com.exoticworlds.engine.noise.cuboid.CuboidStraightWalk;

import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.ChunkPos;

public record CuboidRingPlacement(CuboidFold fold) implements RingPlacement {
    private static final BlockPos RING_ORIGIN = new BlockPos(
            RingPositions.RING_CHUNK_CENTER_BLOCKS, 0, RingPositions.RING_CHUNK_CENTER_BLOCKS);

    @Override
    public boolean isSearchable(int ringIndex, ChunkPos ringChunk) {
        return !this.fold.isOver(ringChunk);
    }

    @Override
    public ChunkPos placeFirst(ChunkPos first, UnaryOperator<ChunkPos> searchAt) {
        ChunkPos carried = ChunkPositions.containing(CuboidStraightWalk.of(this.fold.getCuboidAtlas()).landedBlock(
                RING_ORIGIN,
                SectionPos.sectionToBlockCoord(ChunkPositions.getX(first), RingPositions.RING_CHUNK_CENTER_BLOCKS),
                SectionPos.sectionToBlockCoord(ChunkPositions.getZ(first), RingPositions.RING_CHUNK_CENTER_BLOCKS)));
        ChunkPos answer = searchAt.apply(carried);
        return ChunkPositions.unpack(
                this.fold.foldChunkKeyFrom(ChunkPositions.pack(carried), ChunkPositions.pack(answer)));
    }
}
