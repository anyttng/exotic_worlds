package com.exoticworlds.engine.fold;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public final class BlockHitResults {
    public static BlockHitResult movedHit(BlockHitResult hit, Vec3 location, Direction face, BlockPos block) {
        return new BlockHitResult(location, face, block, hit.isInside(), hit.isWorldBorderHit());
    }

    private BlockHitResults() {
    }
}
