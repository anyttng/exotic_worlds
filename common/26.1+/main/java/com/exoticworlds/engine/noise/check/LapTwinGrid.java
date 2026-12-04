package com.exoticworlds.engine.noise.check;

import java.util.HashMap;
import java.util.Map;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.core.SectionPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.chunk.UpgradeData;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;

final class LapTwinGrid {
    static final int REACH_CHUNKS = 1;
    static final int SIDE_CHUNKS = 2 * REACH_CHUNKS + 1;

    private static final String DUMMY_ID = "DUMMY";
    private static final String ID_KEY = "id";
    private static final String X_KEY = "x";
    private static final String Y_KEY = "y";
    private static final String Z_KEY = "z";
    private static final int POST_PROCESS_SKIPPED = Block.UPDATE_KNOWN_SHAPE;

    private final ServerLevel level;
    private final ChunkAccess[] chunks;
    private final int centerX;
    private final int centerZ;
    private final FeatureRecording recording;
    private final Map<Long, ChunkAccess> pastTheReach = new HashMap<>();

    LapTwinGrid(ServerLevel level, ChunkAccess[] chunks, FeatureRecording recording) {
        this.level = level;
        this.chunks = chunks;
        ChunkPos center = centerOf(chunks).getPos();
        this.centerX = center.x();
        this.centerZ = center.z();
        this.recording = recording;
    }

    static int indexOf(int offsetX, int offsetZ) {
        return (offsetZ + REACH_CHUNKS) * SIDE_CHUNKS + offsetX + REACH_CHUNKS;
    }

    static ChunkAccess centerOf(ChunkAccess[] chunks) {
        return chunks[indexOf(0, 0)];
    }

    private @Nullable ChunkAccess getChunkAt(int chunkX, int chunkZ) {
        int offsetX = chunkX - this.centerX;
        int offsetZ = chunkZ - this.centerZ;
        if (Math.abs(offsetX) > REACH_CHUNKS || Math.abs(offsetZ) > REACH_CHUNKS) {
            return null;
        }

        return this.chunks[indexOf(offsetX, offsetZ)];
    }

    boolean hasChunk(int chunkX, int chunkZ) {
        return this.getChunkAt(chunkX, chunkZ) != null;
    }

    ChunkAccess getChunkFor(BlockPos pos) {
        return this.getChunkOrPast(SectionPos.blockToSectionCoord(pos.getX()), SectionPos.blockToSectionCoord(pos.getZ()));
    }

    ChunkAccess takeChunk(int chunkX, int chunkZ) {
        ChunkAccess chunk = this.getChunkOrPast(chunkX, chunkZ);
        this.recording.took(chunk);
        return chunk;
    }

    private ChunkAccess getChunkOrPast(int chunkX, int chunkZ) {
        ChunkAccess chunk = this.getChunkAt(chunkX, chunkZ);
        if (chunk != null) {
            return chunk;
        }

        this.recording.isPastTheReach();
        return this.pastTheReach.computeIfAbsent(ChunkPos.pack(chunkX, chunkZ),
                _ -> new ProtoChunk(new ChunkPos(chunkX, chunkZ), UpgradeData.EMPTY, this.level,
                        this.level.palettedContainerFactory(), null));
    }

    boolean isWithinReach(BlockPos pos) {
        boolean isWithin = this.getChunkAt(SectionPos.blockToSectionCoord(pos.getX()),
                SectionPos.blockToSectionCoord(pos.getZ())) != null;
        if (!isWithin) {
            this.recording.isPastTheReach();
        }

        return isWithin;
    }

    BlockState getBlockState(BlockPos pos) {
        return this.isWithinReach(pos) ? this.getChunkFor(pos).getBlockState(pos) : Blocks.AIR.defaultBlockState();
    }

    FluidState getFluidState(BlockPos pos) {
        return this.isWithinReach(pos) ? this.getChunkFor(pos).getFluidState(pos) : Fluids.EMPTY.defaultFluidState();
    }

    int getHeight(Heightmap.Types type, int x, int z) {
        ChunkAccess chunk = this.getChunkAt(SectionPos.blockToSectionCoord(x), SectionPos.blockToSectionCoord(z));
        if (chunk == null) {
            this.recording.isPastTheReach();
            return this.level.getMinY();
        }

        return chunk.getHeight(type, SectionPos.sectionRelative(x), SectionPos.sectionRelative(z)) + 1;
    }

    Holder<Biome> getNoiseBiome(int quartX, int quartY, int quartZ) {
        ChunkAccess chunk = this.getChunkAt(QuartPos.toSection(quartX), QuartPos.toSection(quartZ));
        return chunk != null
                ? chunk.getNoiseBiome(quartX, quartY, quartZ)
                : this.level.getUncachedNoiseBiome(quartX, quartY, quartZ);
    }

    @Nullable BlockEntity getBlockEntity(BlockPos pos) {
        if (!this.isWithinReach(pos)) {
            return null;
        }

        ChunkAccess chunk = this.getChunkFor(pos);
        BlockEntity blockEntity = chunk.getBlockEntity(pos);
        if (blockEntity != null) {
            return blockEntity;
        }

        CompoundTag tag = chunk.getBlockEntityNbt(pos);
        BlockState state = chunk.getBlockState(pos);
        if (tag == null) {
            return null;
        }

        if (DUMMY_ID.equals(tag.getStringOr(ID_KEY, ""))) {
            blockEntity = state.getBlock() instanceof EntityBlock entityBlock ? entityBlock.newBlockEntity(pos, state) : null;
        } else {
            blockEntity = BlockEntity.loadStatic(pos, state, tag, this.level.registryAccess());
        }

        if (blockEntity != null) {
            chunk.setBlockEntity(blockEntity);
        }

        return blockEntity;
    }

    boolean trySetBlock(BlockGetter region, BlockPos pos, BlockState blockState, @Block.UpdateFlags int updateFlags) {
        if (!this.isWithinReach(pos)) {
            return false;
        }

        ChunkAccess chunk = this.getChunkFor(pos);
        BlockState oldState = chunk.setBlockState(pos, blockState, updateFlags);
        this.recording.wrote(pos, blockState);
        if (blockState.hasBlockEntity()) {
            CompoundTag tag = new CompoundTag();
            tag.putInt(X_KEY, pos.getX());
            tag.putInt(Y_KEY, pos.getY());
            tag.putInt(Z_KEY, pos.getZ());
            tag.putString(ID_KEY, DUMMY_ID);
            chunk.setBlockEntityNbt(tag);
        } else if (oldState != null && oldState.hasBlockEntity()) {
            chunk.removeBlockEntity(pos);
        }

        if ((updateFlags & POST_PROCESS_SKIPPED) == 0) {
            BlockPos postProcessPos = blockState.getPostProcessPos(region, pos);
            if (postProcessPos != null && this.isWithinReach(postProcessPos)) {
                ChunkPostProcessing.markPos(this.getChunkFor(postProcessPos), postProcessPos);
            }
        }

        return true;
    }

    boolean tryDestroyBlock(BlockGetter region, BlockPos pos) {
        return !this.getBlockState(pos).isAir()
                && this.trySetBlock(region, pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
    }

    boolean tryAddEntity(Entity entity) {
        if (!this.isWithinReach(entity.blockPosition())) {
            return false;
        }

        this.getChunkFor(entity.blockPosition()).addEntity(entity);
        return true;
    }
}
