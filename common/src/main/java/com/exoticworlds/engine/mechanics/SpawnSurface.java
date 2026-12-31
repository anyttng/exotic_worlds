package com.exoticworlds.engine.mechanics;

import com.exoticworlds.core.world.SpawnPoint;

import net.minecraft.core.BlockPos;

public interface SpawnSurface {
    BlockPos walked(BlockPos searchOrigin, int blockX, int blockZ);

    BlockPos nearestTo(SpawnPoint point, int blockX, int blockZ);
}
