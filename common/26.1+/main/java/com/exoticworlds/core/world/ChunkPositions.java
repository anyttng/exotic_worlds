package com.exoticworlds.core.world;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;

public final class ChunkPositions {
    public static int getX(ChunkPos pos) {
        return pos.x();
    }

    public static int getZ(ChunkPos pos) {
        return pos.z();
    }

    public static long pack(ChunkPos pos) {
        return pos.pack();
    }

    public static long pack(int x, int z) {
        return ChunkPos.pack(x, z);
    }

    public static ChunkPos unpack(long key) {
        return ChunkPos.unpack(key);
    }

    public static ChunkPos containing(BlockPos pos) {
        return ChunkPos.containing(pos);
    }

    private ChunkPositions() {
    }
}
