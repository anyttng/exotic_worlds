package com.exoticworlds.shape.cuboid.seam;

import com.exoticworlds.core.fold.cuboid.CuboidFold;
import com.exoticworlds.core.world.SpawnPoint;
import com.exoticworlds.engine.mechanics.SpawnSurface;
import com.exoticworlds.engine.noise.cuboid.CuboidStraightWalk;

import net.minecraft.core.BlockPos;

public record CuboidSpawnSurface(CuboidFold fold, CuboidStraightWalk walk) implements SpawnSurface {
    public CuboidSpawnSurface(CuboidFold fold) {
        this(fold, CuboidStraightWalk.of(fold.getCuboidAtlas()));
    }

    @Override
    public BlockPos walked(BlockPos searchOrigin, int blockX, int blockZ) {
        return this.walk.landedBlock(searchOrigin, blockX, blockZ);
    }

    @Override
    public BlockPos nearestTo(SpawnPoint point, int blockX, int blockZ) {
        return this.fold.nearestCopy(
                new BlockPos(point.getBlockX(), 0, point.getBlockZ()), new BlockPos(blockX, 0, blockZ));
    }
}
