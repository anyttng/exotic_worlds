package com.exoticworlds.compat.embersatlas;

import org.jspecify.annotations.Nullable;

import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.world.ChunkPositions;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;

public final class NearRegions {
    private final int reachRegions;
    private LongOpenHashSet regions = new LongOpenHashSet();
    private @Nullable WorldFold fold;
    private int centerX;
    private int centerZ;

    public NearRegions(int reachRegions) {
        this.reachRegions = reachRegions;
    }

    public boolean isNear(@Nullable WorldFold fold, int centerX, int centerZ, int regionX, int regionZ) {
        if (fold == null) {
            return false;
        }

        if (fold != this.fold || centerX != this.centerX || centerZ != this.centerZ) {
            this.fold = fold;
            this.centerX = centerX;
            this.centerZ = centerZ;
            this.regions = new LongOpenHashSet(
                    EmbersAtlasFold.regionsAround(fold, centerX, centerZ, this.reachRegions));
        }

        return this.regions.contains(ChunkPositions.pack(regionX, regionZ));
    }
}
