package com.exoticworlds.engine.seam;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import com.exoticworlds.core.fold.DeckTransformation;
import com.exoticworlds.core.fold.WorldFold;

import net.minecraft.server.level.ChunkTrackingView;
import net.minecraft.world.level.ChunkPos;

public record SeatChanges(List<ChunkPos> reseated, List<ChunkPos> leaving) {
    public record Around(ChunkPos center, int reachChunks, ChunkTrackingView view) {
    }

    private record Seats(ChunkPos main, Set<ChunkPos> all) {
        static Seats of(ClientPosition clientPosition, WorldFold fold, Around around, ChunkPos chunk) {
            List<DeckTransformation> moves = clientPosition.nearestCopyTransformationsInView(fold, around.center(), chunk);
            ChunkPos main = moves.getFirst().apply(chunk);
            Set<ChunkPos> all = new HashSet<>(Set.of(main));
            for (DeckTransformation move : moves) {
                ChunkPos seat = move.apply(chunk);
                if (around.center().getChessboardDistance(seat) <= around.reachChunks()) {
                    all.add(seat);
                }
            }

            return new Seats(main, all);
        }
    }

    private record Move(Seats held, Seats next) {
        boolean isChanging() {
            return !this.held.equals(this.next);
        }

        Set<ChunkPos> touched() {
            Set<ChunkPos> touched = new HashSet<>(this.held.all());
            touched.addAll(this.next.all());
            return touched;
        }
    }

    public static SeatChanges between(ClientPosition clientPosition, WorldFold fold, Around heldAround,
            Around nextAround) {
        Set<ChunkPos> held = chunksOf(heldAround.view());
        Set<ChunkPos> next = chunksOf(nextAround.view());
        Set<ChunkPos> either = new LinkedHashSet<>(held);
        either.addAll(next);

        Map<ChunkPos, Set<ChunkPos>> touchedSeats = new HashMap<>();
        Set<ChunkPos> changing = new LinkedHashSet<>();
        for (ChunkPos chunk : either) {
            Move move = new Move(Seats.of(clientPosition, fold, heldAround, chunk),
                    Seats.of(clientPosition, fold, nextAround, chunk));
            touchedSeats.put(chunk, move.touched());
            if (move.isChanging() || held.contains(chunk) != next.contains(chunk)) {
                changing.add(chunk);
            }
        }

        addChunksSharingSeats(changing, touchedSeats);
        List<ChunkPos> reseated = new ArrayList<>();
        List<ChunkPos> leaving = new ArrayList<>();
        for (ChunkPos chunk : changing) {
            if (held.contains(chunk)) {
                (next.contains(chunk) ? reseated : leaving).add(chunk);
            }
        }

        return new SeatChanges(reseated, leaving);
    }

    private static Set<ChunkPos> chunksOf(ChunkTrackingView view) {
        Set<ChunkPos> chunks = new LinkedHashSet<>();
        view.forEach(chunks::add);
        return chunks;
    }

    private static void addChunksSharingSeats(Set<ChunkPos> changing,
            Map<ChunkPos, Set<ChunkPos>> touchedSeats) {
        Map<ChunkPos, List<ChunkPos>> chunksBySeat = new HashMap<>();
        touchedSeats.forEach((chunk, seats) -> {
            for (ChunkPos seat : seats) {
                chunksBySeat.computeIfAbsent(seat, key -> new ArrayList<>()).add(chunk);
            }
        });

        Deque<ChunkPos> unread = new ArrayDeque<>(changing);
        while (!unread.isEmpty()) {
            for (ChunkPos seat : touchedSeats.getOrDefault(unread.remove(), Set.of())) {
                for (ChunkPos sharing : chunksBySeat.getOrDefault(seat, List.of())) {
                    if (changing.add(sharing)) {
                        unread.add(sharing);
                    }
                }
            }
        }
    }
}
