package com.exoticworlds.engine.client;

import org.jspecify.annotations.Nullable;

import com.exoticworlds.core.fold.FoldOrientation;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;

import net.minecraft.world.level.ChunkPos;

public final class HeldChunkSeats {
    private static final HeldChunkSeats CLIENT = new HeldChunkSeats();

    private final Long2ObjectOpenHashMap<Seat> seats = new Long2ObjectOpenHashMap<>();
    private @Nullable Object level;

    public record Seat(ChunkPos canonical, FoldOrientation toCanonical) {
    }

    public static HeldChunkSeats client() {
        return CLIENT;
    }

    public void record(Object level, long clientChunk, long canonicalChunk, FoldOrientation toCanonical) {
        if (level != this.level) {
            this.seats.clear();
            this.level = level;
        }

        this.seats.put(clientChunk, new Seat(ChunkPos.unpack(canonicalChunk), toCanonical));
    }

    public void forget(Object level, long clientChunk) {
        if (level == this.level) {
            this.seats.remove(clientChunk);
        }
    }

    public void clear() {
        this.seats.clear();
        this.level = null;
    }
}
