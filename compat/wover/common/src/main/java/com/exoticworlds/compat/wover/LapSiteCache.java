package com.exoticworlds.compat.wover;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

import com.exoticworlds.core.world.ChunkPositions;

final class LapSiteCache<V> {
    static final int LIMIT = 16384;

    private final Map<Long, V> entries = new ConcurrentHashMap<>();

    private final boolean isBounded;

    LapSiteCache(boolean isBounded) {
        this.isBounded = isBounded;
    }

    static long keyOf(LapSites.Site site) {
        return ChunkPositions.pack(site.x(), site.z());
    }

    V get(long key, Supplier<V> builder) {
        if (!this.isBounded && this.entries.size() > LIMIT) {
            this.entries.clear();
        }

        return this.entries.computeIfAbsent(key, ignored -> builder.get());
    }
}
