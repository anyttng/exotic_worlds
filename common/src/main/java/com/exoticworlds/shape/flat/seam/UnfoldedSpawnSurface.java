package com.exoticworlds.shape.flat.seam;

import com.exoticworlds.core.world.SpawnPoint;
import com.exoticworlds.engine.mechanics.SpawnSurface;

import net.minecraft.core.BlockPos;

public final class UnfoldedSpawnSurface implements SpawnSurface {
    @Override
    public BlockPos walked(BlockPos searchOrigin, int blockX, int blockZ) {
        return new BlockPos(blockX, searchOrigin.getY(), blockZ);
    }

    @Override
    public BlockPos nearestTo(SpawnPoint point, int blockX, int blockZ) {
        return new BlockPos(blockX, 0, blockZ);
    }
}
