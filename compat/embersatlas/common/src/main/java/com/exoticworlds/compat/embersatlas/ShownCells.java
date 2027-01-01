package com.exoticworlds.compat.embersatlas;

import java.util.List;

import org.jspecify.annotations.Nullable;

import com.exoticworlds.compat.map.WorldCopies;
import com.exoticworlds.core.fold.WorldFold;

public record ShownCells(List<WorldCopies.Piece> pieces) {
    public static ShownCells of(WorldFold fold, int minX, int minZ, int maxX, int maxZ) {
        return new ShownCells(WorldCopies.pieces(fold, minX, minZ, maxX, maxZ));
    }

    public boolean isShowingCell(int cellX, int cellZ, int cellBlocks) {
        for (WorldCopies.Piece piece : this.pieces) {
            if (isMeeting(piece, cellX, cellZ, cellBlocks)) {
                return true;
            }
        }

        return false;
    }

    public List<WorldCopies.Copy> copiesOfRegion(int regionX, int regionZ) {
        return this.pieces.stream().filter(piece -> isMeeting(piece, regionX, regionZ, EmbersAtlasFold.REGION_BLOCKS))
                .map(WorldCopies.Piece::copy).toList();
    }

    private static boolean isMeeting(WorldCopies.Piece piece, int cellX, int cellZ, int cellBlocks) {
        long minX = (long) cellX * cellBlocks;
        long minZ = (long) cellZ * cellBlocks;
        return minX < piece.maxX() && minX + cellBlocks > piece.minX()
                && minZ < piece.maxZ() && minZ + cellBlocks > piece.minZ();
    }

    public interface Holder {
        @Nullable ShownCells exotic_worlds$getShownCells();
    }
}
