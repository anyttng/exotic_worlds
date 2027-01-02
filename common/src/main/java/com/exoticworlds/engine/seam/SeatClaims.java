package com.exoticworlds.engine.seam;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.jspecify.annotations.Nullable;

import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.fold.transform.DeckTransformation;
import com.exoticworlds.core.world.ChunkPositions;
import com.exoticworlds.engine.seam.ClientSeats.Around;
import com.exoticworlds.engine.seam.ClientSeats.Ground;

import net.minecraft.world.level.ChunkPos;

final class SeatClaims {
    private enum Rank {
        MAIN,
        CORNER,
        CAMERA,
        AREA
    }

    private record Claim(Ground ground, Rank rank, int sqrMainDistanceChunks) {
        boolean isAhead(Claim other, @Nullable Ground standing) {
            if (this.rank != other.rank) {
                return this.rank.compareTo(other.rank) < 0;
            }

            boolean isStanding = this.ground.isSameAs(standing);
            if (isStanding != other.ground.isSameAs(standing)) {
                return isStanding;
            }

            return this.sqrMainDistanceChunks < other.sqrMainDistanceChunks;
        }
    }

    private final Map<ChunkPos, Map<ChunkPos, Claim>> claimsByChunk = new LinkedHashMap<>();

    static SeatClaims of(ClientPosition clientPosition, WorldFold fold, Around around) {
        SeatClaims claims = new SeatClaims();
        Set<ChunkPos> view = new LinkedHashSet<>();
        around.view().forEach(view::add);
        for (ChunkPos chunk : view) {
            claims.claimedByChunk(clientPosition, fold, around, chunk);
        }

        return claims;
    }

    private void claimedByChunk(ClientPosition clientPosition, WorldFold fold, Around around, ChunkPos chunk) {
        Map<ChunkPos, Claim> claims = new LinkedHashMap<>();
        this.claimsByChunk.put(chunk, claims);
        List<DeckTransformation> moves =
                clientPosition.nearestCopyTransformationsInView(fold, around.center(), chunk);
        int sqrDistanceChunks = sqrDistanceChunks(around.center(), moves.getFirst().apply(chunk));
        claim(claims, chunk, moves.getFirst(), Rank.MAIN, sqrDistanceChunks);
        for (DeckTransformation move : moves) {
            if (around.center().getChessboardDistance(move.apply(chunk)) <= around.reachChunks()) {
                claim(claims, chunk, move, Rank.CORNER, sqrDistanceChunks);
            }
        }

        if (around.camera() != null) {
            DeckTransformation move = clientPosition.nearestCopyTransformation(fold, around.camera(), chunk);
            if (around.camera().getChessboardDistance(move.apply(chunk)) <= around.reachChunks()) {
                claim(claims, chunk, move, Rank.CAMERA, sqrDistanceChunks);
            }
        }

        for (HeldArea area : around.areas()) {
            DeckTransformation move = area.moveOf(clientPosition, fold, chunk);
            if (move != null) {
                claim(claims, chunk, move, Rank.AREA, sqrDistanceChunks);
            }
        }
    }

    private static void claim(Map<ChunkPos, Claim> claims, ChunkPos chunk, DeckTransformation move, Rank rank,
            int sqrMainDistanceChunks) {
        claims.putIfAbsent(move.apply(chunk), new Claim(new Ground(chunk, move), rank, sqrMainDistanceChunks));
    }

    private static int sqrDistanceChunks(ChunkPos from, ChunkPos to) {
        int dx = ChunkPositions.getX(to) - ChunkPositions.getX(from);
        int dz = ChunkPositions.getZ(to) - ChunkPositions.getZ(from);
        return dx * dx + dz * dz;
    }

    Map<ChunkPos, Ground> settle(Map<ChunkPos, Ground> standing) {
        Map<ChunkPos, Claim> winners = new HashMap<>();
        for (Map<ChunkPos, Claim> claims : this.claimsByChunk.values()) {
            claims.forEach((seat, claim) -> winners.merge(seat, claim,
                    (held, next) -> next.isAhead(held, standing.get(seat)) ? next : held));
        }

        Map<ChunkPos, Ground> settled = new HashMap<>();
        winners.forEach((seat, claim) -> settled.put(seat, claim.ground()));
        return settled;
    }

    Map<ChunkPos, List<ChunkPos>> seatsByChunk(Map<ChunkPos, Ground> settled) {
        Map<ChunkPos, List<ChunkPos>> seatsByChunk = new HashMap<>();
        this.claimsByChunk.forEach((chunk, claims) -> {
            List<ChunkPos> seats = new ArrayList<>();
            for (ChunkPos seat : claims.keySet()) {
                Ground ground = settled.get(seat);
                if (ground != null && ground.chunk().equals(chunk)) {
                    seats.add(seat);
                }
            }

            seatsByChunk.put(chunk, seats);
        });
        return seatsByChunk;
    }

    private SeatClaims() {
    }
}
