package com.exoticworlds.compat.electroenergetics;

import com.exoticworlds.core.fold.WorldFold;

import net.minecraft.world.level.ChunkPos;

public final class WireBoxJump {
    private static final int TWO_COPIES = 2;

    public static boolean canReseat(WorldFold fold, ChunkPos from, int fromRadiusChunks, ChunkPos to, int toRadiusChunks) {
        return !from.equals(to) && BoxCopies.count(fold, from, fromRadiusChunks + toRadiusChunks, to) >= TWO_COPIES;
    }

    private WireBoxJump() {
    }
}
