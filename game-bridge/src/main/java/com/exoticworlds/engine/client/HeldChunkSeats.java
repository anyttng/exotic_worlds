package com.exoticworlds.engine.client;

import org.jspecify.annotations.Nullable;

import com.exoticworlds.accessors.SeatedChunk;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.fold.transform.FoldOrientation;
import com.exoticworlds.core.world.ChunkPositions;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongList;
import it.unimi.dsi.fastutil.longs.LongLists;

import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.Vec3;

public final class HeldChunkSeats {
    private static final HeldChunkSeats CLIENT = new HeldChunkSeats();

    private final Long2ObjectOpenHashMap<Seat> seats = new Long2ObjectOpenHashMap<>();
    private final Long2ObjectOpenHashMap<LongList> seatsByCanonical = new Long2ObjectOpenHashMap<>();
    private @Nullable Object level;

    public record Seat(ChunkPos canonical, FoldOrientation toCanonical) {
    }

    public static HeldChunkSeats client() {
        return CLIENT;
    }

    public synchronized void record(Object level, long clientChunk, long canonicalChunk, FoldOrientation toCanonical) {
        if (level != this.level) {
            this.seats.clear();
            this.seatsByCanonical.clear();
            this.level = level;
        }

        dropFromCanonical(clientChunk, this.seats.put(clientChunk,
                new Seat(ChunkPositions.unpack(canonicalChunk), toCanonical)));
        this.seatsByCanonical.computeIfAbsent(canonicalChunk, canonical -> new LongArrayList()).add(clientChunk);
    }

    public synchronized void forget(Object level, long clientChunk) {
        if (level == this.level) {
            dropFromCanonical(clientChunk, this.seats.remove(clientChunk));
        }
    }

    public synchronized void clear() {
        this.seats.clear();
        this.seatsByCanonical.clear();
        this.level = null;
    }

    private void dropFromCanonical(long clientChunk, @Nullable Seat seat) {
        if (seat == null) {
            return;
        }

        long canonical = ChunkPositions.pack(seat.canonical());
        LongList held = this.seatsByCanonical.get(canonical);
        held.rem(clientChunk);
        if (held.isEmpty()) {
            this.seatsByCanonical.remove(canonical);
        }
    }

    public LongList seatsOfNeighbor(Object level, WorldFold fold, @Nullable Object chunk, ChunkPos clientChunk,
            int stepX, int stepZ) {
        Seat seat = seatOf(level, fold, chunk, clientChunk);
        Vec3 step = seat.toCanonical().applyToDelta(new Vec3(stepX, 0.0, stepZ));
        ChunkPos neighbor = fold.fold(new ChunkPos(
                ChunkPositions.getX(seat.canonical()) + (int) Math.round(step.x),
                ChunkPositions.getZ(seat.canonical()) + (int) Math.round(step.z)));
        return seatsOf(level, ChunkPositions.pack(neighbor));
    }

    private synchronized LongList seatsOf(Object level, long canonicalChunk) {
        LongList held = level == this.level ? this.seatsByCanonical.get(canonicalChunk) : null;
        return held == null ? LongLists.EMPTY_LIST : new LongArrayList(held);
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
        Seat held = level == this.level ? this.seats.get(ChunkPositions.pack(clientChunk)) : null;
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
