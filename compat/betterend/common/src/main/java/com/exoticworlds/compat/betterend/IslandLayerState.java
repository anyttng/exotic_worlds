package com.exoticworlds.compat.betterend;

import java.util.List;

import net.minecraft.core.BlockPos;

public record IslandLayerState(List<BlockPos> positions, int lastX, int lastZ, int lastHeight) {
}
