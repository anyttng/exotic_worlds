package com.exoticworlds.engine.fold;

import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;

public final class CountedNeighbors {
    private final LongSet counted = new LongOpenHashSet();

    public boolean tryCount(long neighborNode) {
        return this.counted.add(neighborNode);
    }
}
