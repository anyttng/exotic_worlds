package com.exoticworlds.engine.net;

import java.util.ArrayList;
import java.util.List;

import org.jspecify.annotations.Nullable;

import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.world.ChunkPositions;
import com.exoticworlds.engine.seam.ClientPosition;
import com.exoticworlds.engine.seam.HeldArea;

import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.ChunkPos;

final class PositionSeats {
    static @Nullable ChunkPos seatOf(TranslationContext context, ChunkPos chunkPos, ChunkPos clientPos,
            ChunkPos anchor, int viewReachChunks) {
        return TranslationContext.isWithinView(clientPos, anchor, viewReachChunks)
                ? seatInsideView(context, chunkPos, clientPos, viewReachChunks)
                : seatOutsideView(context, chunkPos);
    }

    private static ChunkPos seatInsideView(TranslationContext context, ChunkPos chunkPos, ChunkPos clientPos,
            int viewReachChunks) {
        ChunkPos cameraPos = cameraCopyInsideView(context, chunkPos, viewReachChunks);
        List<HeldArea> areas = context.clientPosition().getHeldAreas();
        if (cameraPos == null && areas.isEmpty()) {
            return clientPos;
        }

        List<ChunkPos> seats = new ArrayList<>();
        seats.add(clientPos);
        if (cameraPos != null) {
            addSeat(seats, cameraPos);
        }

        for (HeldArea area : areas) {
            ChunkPos areaPos = area.copyOf(context.clientPosition(), context.fold(), chunkPos);
            if (areaPos != null) {
                addSeat(seats, areaPos);
            }
        }

        context.seatPass().sawSeats(seats.size());
        int answered = context.seatPass().getAnswered();
        return answered < seats.size() ? seats.get(answered) : clientPos;
    }

    private static @Nullable ChunkPos seatOutsideView(TranslationContext context, ChunkPos chunkPos) {
        ChunkPos areaPos = heldAreaCopy(context, chunkPos);
        if (areaPos != null) {
            return areaPos;
        }

        ClientPosition clientPosition = context.clientPosition();
        ChunkPos cameraChunk = clientPosition.getCameraChunk();
        return cameraChunk == null ? null : clientPosition.nearestCopy(context.fold(), cameraChunk, chunkPos);
    }

    static List<ChunkPos> forgetCandidates(TranslationContext context, ChunkPos chunkPos, ChunkPos chunkAnchor) {
        WorldFold fold = context.fold();
        ClientPosition clientPosition = context.clientPosition();
        List<ChunkPos> candidates = new ArrayList<>(clientPosition.copiesInReach(fold, clientPosition.getAnchorChunk(),
                chunkPos, TranslationContext.viewReachChunks(fold.getMaxViewDistanceChunks())));
        addSeat(candidates, clientPosition.nearestCopy(fold, chunkAnchor, chunkPos));
        ChunkPos areaPos = heldAreaCopy(context, chunkPos);
        if (areaPos != null) {
            addSeat(candidates, areaPos);
        }

        return candidates;
    }

    static BlockPos movedToChunk(BlockPos pos, ChunkPos chunkPos) {
        int deltaX = ChunkPositions.getX(chunkPos) - SectionPos.blockToSectionCoord(pos.getX());
        int deltaZ = ChunkPositions.getZ(chunkPos) - SectionPos.blockToSectionCoord(pos.getZ());
        return pos.offset(SectionPos.sectionToBlockCoord(deltaX), 0, SectionPos.sectionToBlockCoord(deltaZ));
    }

    private static @Nullable ChunkPos cameraCopyInsideView(TranslationContext context, ChunkPos chunkPos,
            int viewReachChunks) {
        ChunkPos cameraChunk = context.clientPosition().getCameraChunk();
        if (cameraChunk == null) {
            return null;
        }

        ChunkPos cameraPos = context.clientPosition().nearestCopy(context.fold(), cameraChunk, chunkPos);
        return TranslationContext.isWithinView(cameraPos, cameraChunk, viewReachChunks) ? cameraPos : null;
    }

    private static @Nullable ChunkPos heldAreaCopy(TranslationContext context, ChunkPos chunkPos) {
        for (HeldArea area : context.clientPosition().getHeldAreas()) {
            ChunkPos copy = area.copyOf(context.clientPosition(), context.fold(), chunkPos);
            if (copy != null) {
                return copy;
            }
        }

        return null;
    }

    private static void addSeat(List<ChunkPos> seats, ChunkPos seat) {
        if (!seats.contains(seat)) {
            seats.add(seat);
        }
    }

    private PositionSeats() {
    }
}
