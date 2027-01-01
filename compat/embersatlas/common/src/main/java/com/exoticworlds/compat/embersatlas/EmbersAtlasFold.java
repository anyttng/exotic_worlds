package com.exoticworlds.compat.embersatlas;

import java.util.ArrayList;
import java.util.List;

import org.jspecify.annotations.Nullable;

import com.exoticworlds.compat.map.AxisCopies;
import com.exoticworlds.compat.map.ClientFolds;
import com.exoticworlds.compat.map.WorldCopies;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.world.ChunkPositions;
import com.exoticworlds.shape.flat.fold.PeriodicFold;

import it.unimi.dsi.fastutil.longs.LongLinkedOpenHashSet;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.Vec3;

import dev.tysontheember.embersatlas.map.MapWorld;

public final class EmbersAtlasFold {
    public static final int CHUNK_BLOCKS = 16;
    public static final int REGION_CHUNKS = 32;
    public static final int REGION_BLOCKS = REGION_CHUNKS * CHUNK_BLOCKS;
    private static final int SHADING_MARGIN_BLOCKS = 4;
    private static final int MASK_WORD_BITS = Long.SIZE;

    public static @Nullable PeriodicFold of(MapWorld map) {
        return PeriodicFold.of(ClientFolds.of(ResourceKey.create(Registries.DIMENSION, map.dimension)));
    }

    public static @Nullable PeriodicFold getCurrent() {
        return PeriodicFold.of(ClientFolds.getCurrent());
    }

    public static BlockPos foldBlock(@Nullable WorldFold fold, int blockX, int blockZ) {
        return ClientFolds.fold(fold, new BlockPos(blockX, 0, blockZ));
    }

    public static ChunkPos foldChunk(@Nullable WorldFold fold, int chunkX, int chunkZ) {
        return ClientFolds.fold(fold, new ChunkPos(chunkX, chunkZ));
    }

    public static WorldCopies.Copy copyAt(@Nullable WorldFold fold, double blockX, double blockZ) {
        BlockPos block = BlockPos.containing(blockX, 0.0, blockZ);
        BlockPos folded = ClientFolds.fold(fold, block);
        return new WorldCopies.Copy(block.getX() - folded.getX(), block.getZ() - folded.getZ());
    }

    public static int regionOfBlock(int block) {
        return Math.floorDiv(block, REGION_BLOCKS);
    }

    public static int regionOfChunk(int chunk) {
        return Math.floorDiv(chunk, REGION_CHUNKS);
    }

    public static int localBlock(int block) {
        return Math.floorMod(block, REGION_BLOCKS);
    }

    public static int localBlockInChunk(int chunk, int block) {
        return localBlock(chunk * CHUNK_BLOCKS) + Math.floorMod(block, CHUNK_BLOCKS);
    }

    public static int tileOf(ChunkPos chunk) {
        return Math.floorMod(ChunkPositions.getZ(chunk), REGION_CHUNKS) * REGION_CHUNKS
                + Math.floorMod(ChunkPositions.getX(chunk), REGION_CHUNKS);
    }

    public static boolean isInsideWorld(@Nullable WorldFold fold, int minX, int minZ, int maxX, int maxZ) {
        AxisCopies x = AxisCopies.of(fold, Direction.Axis.X);
        AxisCopies z = AxisCopies.of(fold, Direction.Axis.Z);
        return x.clipMin(minX) == minX && x.clipMax(maxX) == maxX && z.clipMin(minZ) == minZ && z.clipMax(maxZ) == maxZ;
    }

    public static boolean isTileShadedInsideWorld(@Nullable WorldFold fold, int minX, int minZ) {
        return isInsideWorld(fold, minX - SHADING_MARGIN_BLOCKS, minZ - SHADING_MARGIN_BLOCKS,
                minX + CHUNK_BLOCKS + SHADING_MARGIN_BLOCKS, minZ + CHUNK_BLOCKS + SHADING_MARGIN_BLOCKS);
    }

    public static long[] regionsMeeting(@Nullable WorldFold fold, int minX, int minZ, int maxX, int maxZ) {
        return WorldCopies.Window.of(fold, minX, minZ, maxX, maxZ).canonicalCells(REGION_BLOCKS);
    }

    public static long[] regionsAround(@Nullable WorldFold fold, int regionX, int regionZ, int reachRegions) {
        return regionsMeeting(fold, (regionX - reachRegions) * REGION_BLOCKS, (regionZ - reachRegions) * REGION_BLOCKS,
                (regionX + reachRegions + 1) * REGION_BLOCKS, (regionZ + reachRegions + 1) * REGION_BLOCKS);
    }

    public static long[] regionsShadingAcrossEdge(@Nullable WorldFold fold, int regionX, int regionZ) {
        int minX = regionX * REGION_BLOCKS - SHADING_MARGIN_BLOCKS;
        int minZ = regionZ * REGION_BLOCKS - SHADING_MARGIN_BLOCKS;
        int maxX = (regionX + 1) * REGION_BLOCKS + SHADING_MARGIN_BLOCKS;
        int maxZ = (regionZ + 1) * REGION_BLOCKS + SHADING_MARGIN_BLOCKS;
        return isInsideWorld(fold, minX, minZ, maxX, maxZ)
                ? new long[0]
                : regionsMeeting(fold, minX, minZ, maxX, maxZ);
    }

    public static long[] chunksAcrossEdge(@Nullable WorldFold fold, int regionX, int regionZ) {
        AxisCopies x = AxisCopies.ofChunks(fold, Direction.Axis.X);
        AxisCopies z = AxisCopies.ofChunks(fold, Direction.Axis.Z);
        int minX = x.clipMin(regionX * REGION_CHUNKS);
        int maxX = x.clipMax((regionX + 1) * REGION_CHUNKS);
        int minZ = z.clipMin(regionZ * REGION_CHUNKS);
        int maxZ = z.clipMax((regionZ + 1) * REGION_CHUNKS);
        boolean isRegionOutside = minX >= maxX || minZ >= maxZ;
        if (isRegionOutside || isInsideWorld(fold, (minX - 1) * CHUNK_BLOCKS, (minZ - 1) * CHUNK_BLOCKS,
                (maxX + 1) * CHUNK_BLOCKS, (maxZ + 1) * CHUNK_BLOCKS)) {
            return new long[0];
        }

        LongLinkedOpenHashSet across = new LongLinkedOpenHashSet();
        for (int chunkX = minX - 1; chunkX <= maxX; chunkX++) {
            addAcross(fold, across, chunkX, minZ - 1);
            addAcross(fold, across, chunkX, maxZ);
        }

        for (int chunkZ = minZ; chunkZ < maxZ; chunkZ++) {
            addAcross(fold, across, minX - 1, chunkZ);
            addAcross(fold, across, maxX, chunkZ);
        }

        return across.toLongArray();
    }

    private static void addAcross(@Nullable WorldFold fold, LongLinkedOpenHashSet across, int chunkX, int chunkZ) {
        ChunkPos folded = foldChunk(fold, chunkX, chunkZ);
        if (ChunkPositions.getX(folded) != chunkX || ChunkPositions.getZ(folded) != chunkZ) {
            across.add(ChunkPositions.pack(folded));
        }
    }

    public static List<ChunkPos> canonicalCenters(@Nullable WorldFold fold, int chunkX, int chunkZ, int reachChunks) {
        ChunkPos folded = foldChunk(fold, chunkX, chunkZ);
        List<ChunkPos> centers = new ArrayList<>();
        centers.add(folded);
        for (WorldCopies.Copy copy : WorldCopies.meeting(fold, (chunkX - reachChunks) * CHUNK_BLOCKS,
                (chunkZ - reachChunks) * CHUNK_BLOCKS, (chunkX + reachChunks + 1) * CHUNK_BLOCKS,
                (chunkZ + reachChunks + 1) * CHUNK_BLOCKS)) {
            ChunkPos center = new ChunkPos(chunkX - copy.dx() / CHUNK_BLOCKS, chunkZ - copy.dz() / CHUNK_BLOCKS);
            if (!center.equals(folded)) {
                centers.add(center);
            }
        }

        return centers;
    }

    public static long[] withOutsideHeld(@Nullable WorldFold fold, int regionX, int regionZ, long[] have) {
        AxisCopies x = AxisCopies.ofChunks(fold, Direction.Axis.X);
        AxisCopies z = AxisCopies.ofChunks(fold, Direction.Axis.Z);
        int originX = regionX * REGION_CHUNKS;
        int originZ = regionZ * REGION_CHUNKS;
        int minX = x.clipMin(originX) - originX;
        int maxX = x.clipMax(originX + REGION_CHUNKS) - originX;
        int minZ = z.clipMin(originZ) - originZ;
        int maxZ = z.clipMax(originZ + REGION_CHUNKS) - originZ;
        long[] held = have.clone();
        for (int tile = 0; tile < REGION_CHUNKS * REGION_CHUNKS; tile++) {
            int tileX = tile % REGION_CHUNKS;
            int tileZ = tile / REGION_CHUNKS;
            if (tileX < minX || tileX >= maxX || tileZ < minZ || tileZ >= maxZ) {
                held[tile / MASK_WORD_BITS] |= 1L << tile % MASK_WORD_BITS;
            }
        }

        return held;
    }

    public static double sqrDistanceToRegionBlocks(WorldFold fold, double blockX, double blockZ, long region) {
        Vec3 from = new Vec3(blockX, 0.0, blockZ);
        return fold.nearestCopy(from, regionCenter(region)).distanceToSqr(from);
    }

    public static ChunkPos nearestRegion(WorldFold fold, long ref, int regionX, int regionZ) {
        Vec3 nearest = fold.nearestCopy(regionCenter(ref), regionCenter(ChunkPositions.pack(regionX, regionZ)));
        return new ChunkPos(regionOfBlock(Mth.floor(nearest.x)), regionOfBlock(Mth.floor(nearest.z)));
    }

    private static Vec3 regionCenter(long region) {
        ChunkPos cell = ChunkPositions.unpack(region);
        return new Vec3((ChunkPositions.getX(cell) + 0.5) * REGION_BLOCKS, 0.0,
                (ChunkPositions.getZ(cell) + 0.5) * REGION_BLOCKS);
    }

    private EmbersAtlasFold() {
    }
}
