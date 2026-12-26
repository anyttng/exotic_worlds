package com.exoticworlds.core.fold;

import java.util.ArrayList;
import java.util.List;

import net.minecraft.world.level.ChunkPos;

public final class LatticeCopies {
    public static List<ChunkPos> inReach(TranslationLattice lattice, ChunkPos ref, ChunkPos nearest, int reachChunks) {
        int[] xLaps = candidateLaps(lattice.getX(), nearest.x, nearest.x - ref.x, reachChunks);
        int[] zLaps = candidateLaps(lattice.getZ(), nearest.z, nearest.z - ref.z, reachChunks);
        List<ChunkPos> copies = new ArrayList<>(xLaps.length * zLaps.length);
        for (int xLap : xLaps) {
            for (int zLap : zLaps) {
                copies.add(new ChunkPos(
                        nearest.x + xLap * lattice.getX().domainLength + zLap * lattice.getSkew(),
                        nearest.z + zLap * lattice.getZ().domainLength));
            }
        }

        return copies;
    }

    private static int[] candidateLaps(WrapDomain domain, int nearest, int delta, int reachChunks) {
        if (Math.abs(delta) <= reachChunks || !domain.isLooped() || domain.isForeign(nearest)) {
            return new int[] {0};
        }

        return new int[] {0, delta > 0 ? -1 : 1};
    }

    private LatticeCopies() {
    }
}
