package com.exoticworlds.shape.flat.fold;

import java.util.ArrayList;
import java.util.List;

import com.exoticworlds.core.world.ChunkPositions;

import net.minecraft.world.level.ChunkPos;

public final class LatticeCopies {
    public static List<ChunkPos> inReach(TranslationLattice lattice, ChunkPos ref, ChunkPos nearest, int reachChunks) {
        int[] xLaps = lattice.getX().lapsInReach(ChunkPositions.getX(ref), ChunkPositions.getX(nearest), reachChunks);
        int[] zLaps = lattice.getZ().lapsInReach(ChunkPositions.getZ(ref), ChunkPositions.getZ(nearest), reachChunks);
        List<ChunkPos> copies = new ArrayList<>(xLaps.length * zLaps.length);
        for (int xLap : xLaps) {
            for (int zLap : zLaps) {
                copies.add(new ChunkPos(
                        ChunkPositions.getX(nearest) + xLap * lattice.getX().domainLength + zLap * lattice.getSkew(),
                        ChunkPositions.getZ(nearest) + zLap * lattice.getZ().domainLength));
            }
        }

        return copies;
    }

    private LatticeCopies() {
    }
}
