package com.exoticworlds.compat.betterend;

import net.minecraft.core.BlockPos;

public final class SeatedIslandPos extends BlockPos {
    private final BlockPos canonical;

    SeatedIslandPos(int seatedX, int y, int seatedZ, BlockPos canonical) {
        super(seatedX, y, seatedZ);
        this.canonical = canonical;
    }

    public BlockPos getCanonical() {
        return this.canonical;
    }
}
