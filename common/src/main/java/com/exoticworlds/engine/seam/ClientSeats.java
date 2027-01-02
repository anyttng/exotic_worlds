package com.exoticworlds.engine.seam;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.jspecify.annotations.Nullable;

import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.fold.transform.DeckTransformation;
import com.google.common.collect.MapMaker;

import net.minecraft.server.level.ChunkTrackingView;
import net.minecraft.world.level.ChunkPos;

public final class ClientSeats {
    public record Around(ChunkPos center, int reachChunks, ChunkTrackingView view, @Nullable ChunkPos camera,
            List<HeldArea> areas) {
    }

    record Ground(ChunkPos chunk, DeckTransformation move) {
        boolean isSameAs(@Nullable Ground other) {
            return other != null && this.chunk.equals(other.chunk)
                    && this.move.getOrientation().equals(other.move.getOrientation());
        }
    }

    private final Map<ChunkPos, Ground> standing = new HashMap<>();
    private final Map<ChunkPos, Set<ChunkPos>> standingByChunk = new HashMap<>();
    private final Set<ChunkPos> sent = new HashSet<>();
    private final Set<ChunkPos> waiting = new LinkedHashSet<>();
    private final Map<Object, Set<ChunkPos>> addressed = new MapMaker().weakKeys().makeMap();
    private Map<ChunkPos, Ground> wanted = Map.of();
    private Map<ChunkPos, List<ChunkPos>> wantedByChunk = Map.of();
    private @Nullable Around around;

    public synchronized void clear() {
        this.standing.clear();
        this.standingByChunk.clear();
        this.sent.clear();
        this.waiting.clear();
        this.addressed.clear();
        this.wanted = Map.of();
        this.wantedByChunk = Map.of();
        this.around = null;
    }

    public synchronized Map<ChunkPos, Set<ChunkPos>> reseat(ClientPosition clientPosition, WorldFold fold,
            Around next) {
        if (next.equals(this.around)) {
            return Map.of();
        }

        SeatClaims claims = SeatClaims.of(clientPosition, fold, next);
        this.wanted = claims.settle(this.standing);
        this.wantedByChunk = claims.seatsByChunk(this.wanted);
        this.around = next;
        this.sent.retainAll(this.wantedByChunk.keySet());
        this.waiting.clear();
        for (ChunkPos chunk : this.sent) {
            if (!missingSeats(chunk).isEmpty()) {
                this.waiting.add(chunk);
            }
        }

        Map<ChunkPos, Set<ChunkPos>> leaving = new LinkedHashMap<>();
        this.standing.forEach((seat, ground) -> {
            if (!this.wanted.containsKey(seat)) {
                leaving.computeIfAbsent(ground.chunk(), chunk -> new LinkedHashSet<>()).add(seat);
            }
        });
        return leaving;
    }

    public synchronized boolean hasWaiting() {
        return !this.waiting.isEmpty();
    }

    public synchronized List<ChunkPos> getWaiting() {
        return List.copyOf(this.waiting);
    }

    public synchronized void address(Object packet, Set<ChunkPos> seats) {
        this.addressed.put(packet, Set.copyOf(seats));
    }

    public synchronized void addressToMissing(Object packet, ChunkPos chunk) {
        Set<ChunkPos> missing = missingSeats(chunk);
        if (!missing.isEmpty()) {
            address(packet, missing);
        }
    }

    public synchronized @Nullable List<DeckTransformation> sendingMoves(Object packet, ChunkPos chunk) {
        List<ChunkPos> seats = this.wantedByChunk.get(chunk);
        if (seats == null) {
            return null;
        }

        this.sent.add(chunk);
        Set<ChunkPos> only = this.addressed.get(packet);
        List<DeckTransformation> moves = new ArrayList<>(seats.size());
        for (ChunkPos seat : seats) {
            Ground ground = this.wanted.get(seat);
            if (ground != null && (only == null || only.contains(seat))) {
                moves.add(ground.move());
            }
        }

        return moves;
    }

    public boolean isStanding(ChunkPos chunk) {
        List<DeckTransformation> standing = standingMoves(chunk);
        return standing == null || !standing.isEmpty();
    }

    public synchronized @Nullable List<DeckTransformation> standingMoves(ChunkPos chunk) {
        List<ChunkPos> seats = this.wantedByChunk.get(chunk);
        Set<ChunkPos> held = this.standingByChunk.get(chunk);
        if (held == null) {
            return seats == null ? null : List.of();
        }

        Set<ChunkPos> mainFirst = new LinkedHashSet<>(seats == null ? List.of() : seats);
        mainFirst.retainAll(held);
        mainFirst.addAll(held);
        List<DeckTransformation> moves = new ArrayList<>(mainFirst.size());
        for (ChunkPos seat : mainFirst) {
            Ground ground = this.standing.get(seat);
            if (ground != null) {
                moves.add(ground.move());
            }
        }

        return moves;
    }

    public synchronized void stand(ChunkPos chunk, DeckTransformation move) {
        ChunkPos seat = move.apply(chunk);
        dropStanding(seat);
        this.standing.put(seat, new Ground(chunk, move));
        this.standingByChunk.computeIfAbsent(chunk, key -> new LinkedHashSet<>()).add(seat);
        if (missingSeats(chunk).isEmpty()) {
            this.waiting.remove(chunk);
        }
    }

    public synchronized void standBeforeSeating(ChunkPos chunk, DeckTransformation move) {
        if (this.around == null) {
            this.sent.add(chunk);
            stand(chunk, move);
        }
    }

    public synchronized @Nullable List<ChunkPos> forgetSeats(Object packet, ChunkPos chunk) {
        Set<ChunkPos> only = this.addressed.get(packet);
        Set<ChunkPos> held = this.standingByChunk.get(chunk);
        if (held == null) {
            return only == null && !this.wantedByChunk.containsKey(chunk) ? null : List.of();
        }

        List<ChunkPos> forgotten = new ArrayList<>();
        for (ChunkPos seat : List.copyOf(held)) {
            Ground next = this.wanted.get(seat);
            boolean isLeaving = only == null ? next == null || next.chunk().equals(chunk) : only.contains(seat);
            if (isLeaving) {
                dropStanding(seat);
                forgotten.add(seat);
            }
        }

        if (only == null) {
            this.sent.remove(chunk);
            this.waiting.remove(chunk);
        }

        return forgotten;
    }

    public synchronized List<ChunkPos> withoutStanding(List<ChunkPos> seats) {
        return seats.stream().filter(seat -> !this.standing.containsKey(seat)).toList();
    }

    private Set<ChunkPos> missingSeats(ChunkPos chunk) {
        Set<ChunkPos> missing = new LinkedHashSet<>();
        for (ChunkPos seat : this.wantedByChunk.getOrDefault(chunk, List.of())) {
            Ground ground = this.wanted.get(seat);
            if (ground != null && !ground.isSameAs(this.standing.get(seat))) {
                missing.add(seat);
            }
        }

        return missing;
    }

    private void dropStanding(ChunkPos seat) {
        Ground ground = this.standing.remove(seat);
        if (ground == null) {
            return;
        }

        this.standingByChunk.computeIfPresent(ground.chunk(), (chunk, held) -> {
            held.remove(seat);
            return held.isEmpty() ? null : held;
        });
    }
}
