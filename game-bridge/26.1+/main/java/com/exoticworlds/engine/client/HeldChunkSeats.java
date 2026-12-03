package com.exoticworlds.engine.client;

import org.jspecify.annotations.Nullable;

import com.exoticworlds.accessors.SeatedChunk;
import com.exoticworlds.core.fold.FoldOrientation;
import com.exoticworlds.core.fold.WorldFold;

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

    public synchronized void record(Object level, long clientChunk, long canonicalChunk, FoldOrientation toCanonical) {
        if (level != this.level) {
            this.seats.clear();
            this.level = level;
        }

        this.seats.put(clientChunk, new Seat(ChunkPos.unpack(canonicalChunk), toCanonical));
    }

    public synchronized void forget(Object level, long clientChunk) {
        if (level == this.level) {
            this.seats.remove(clientChunk);
        }
    }

    public synchronized void clear() {
        this.seats.clear();
        this.level = null;
    }

    public Seat seatOf(Object level, @Nullable WorldFold fold, @Nullable Object chunk, ChunkPos clientChunk) {
        if (chunk instanceof SeatedChunk seated) {
            ChunkPos canonical = seated.exotic_worlds$getCanonicalChunk();
            if (canonical != null) {
                return new Seat(canonical, seated.exotic_worlds$getToCanonical());
            }
        }

        return seatOf(level, fold, clientChunk);
    }

    public synchronized Seat seatOf(Object level, @Nullable WorldFold fold, ChunkPos clientChunk) {
        Seat held = level == this.level ? this.seats.get(clientChunk.pack()) : null;
        if (held != null) {
            return held;
        }

        if (fold == null) {
            return new Seat(clientChunk, FoldOrientation.IDENTITY);
        }

        WorldFold.Folded<ChunkPos> folded = fold.foldOriented(clientChunk);
        return new Seat(folded.value(), folded.orientation());
    }
}
