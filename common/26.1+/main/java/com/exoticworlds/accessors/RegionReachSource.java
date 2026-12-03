package com.exoticworlds.accessors;

import org.jspecify.annotations.Nullable;

import net.minecraft.world.level.ChunkPos;

public interface RegionReachSource {
    @Nullable ChunkPos exotic_worlds$nearestPastTheReach(int chunkX, int chunkZ);
}
