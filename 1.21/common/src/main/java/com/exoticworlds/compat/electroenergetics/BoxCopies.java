package com.exoticworlds.compat.electroenergetics;

import java.util.List;

import com.exoticworlds.core.world.CoordinateConstants;
import com.exoticworlds.core.fold.RectangleCopies;
import com.exoticworlds.core.fold.WorldFold;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.AABB;

public final class BoxCopies {
    private static final int BOX_HEIGHT = 1;

    public static ChunkPos seat(WorldFold fold, ChunkPos center, int radiusChunks, ChunkPos chunk) {
        return new ChunkPos(seat(fold, square(center, radiusChunks), middle(center), middle(chunk)));
    }

    public static int count(WorldFold fold, ChunkPos center, int radiusChunks, ChunkPos chunk) {
        return copies(fold, square(center, radiusChunks), middle(chunk)).size();
    }

    public static BlockPos seat(WorldFold fold, BlockPos origin, Vec3i size, BlockPos pos) {
        AABB box = new AABB(origin.getX(), origin.getY(), origin.getZ(), origin.getX() + size.getX(),
                origin.getY() + size.getY(), origin.getZ() + size.getZ());
        return seat(fold, box, origin.offset(size.getX() / 2, size.getY() / 2, size.getZ() / 2), pos);
    }

    private static BlockPos seat(WorldFold fold, AABB box, BlockPos center, BlockPos pos) {
        BlockPos nearest = fold.nearestCopy(center, pos);
        if (isInside(box, nearest)) {
            return nearest;
        }

        BlockPos seated = nearest;
        long seatedSqrDistanceBlocks = Long.MAX_VALUE;
        for (WorldFold.Folded<BlockPos> copy : copies(fold, box, pos)) {
            long sqrDistanceBlocks = horizontalSqrDistanceBlocks(center, copy.value());
            if (sqrDistanceBlocks < seatedSqrDistanceBlocks) {
                seated = copy.value();
                seatedSqrDistanceBlocks = sqrDistanceBlocks;
            }
        }

        return seated;
    }

    private static List<WorldFold.Folded<BlockPos>> copies(WorldFold fold, AABB box, BlockPos pos) {
        return RectangleCopies.inside(fold, box, pos, WorldFold.Folded::new);
    }

    private static AABB square(ChunkPos center, int radiusChunks) {
        return new AABB(blockOf(center.x - radiusChunks), 0, blockOf(center.z - radiusChunks), blockOf(center.x + radiusChunks + 1),
                BOX_HEIGHT, blockOf(center.z + radiusChunks + 1));
    }

    private static BlockPos middle(ChunkPos chunk) {
        return new BlockPos(chunk.getMiddleBlockX(), 0, chunk.getMiddleBlockZ());
    }

    private static int blockOf(int chunk) {
        return chunk * CoordinateConstants.CHUNK_WIDTH_BLOCKS;
    }

    private static boolean isInside(AABB box, BlockPos pos) {
        return pos.getX() >= box.minX && pos.getX() < box.maxX && pos.getZ() >= box.minZ && pos.getZ() < box.maxZ;
    }

    private static long horizontalSqrDistanceBlocks(BlockPos from, BlockPos to) {
        long dx = (long) to.getX() - from.getX();
        long dz = (long) to.getZ() - from.getZ();
        return dx * dx + dz * dz;
    }

    private BoxCopies() {
    }
}
