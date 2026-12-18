package com.exoticworlds.engine.seam;

import java.util.ArrayList;
import java.util.List;

import com.exoticworlds.core.fold.WorldFold;

import net.minecraft.core.QuartPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

public final class RegionBiomeFill {
    private static final int FIRST_PIECE = 0;

    public static List<BoundingBox> piecesOn(WorldFold fold, BoundingBox region, ChunkPos chunk) {
        List<BoundingBox> pieces = new ArrayList<>();
        for (WorldFold.Folded<BoundingBox> piece : fold.split(region)) {
            if (isMeeting(piece.value(), chunk)) {
                pieces.add(piece.value());
            }
        }

        return pieces;
    }

    private static boolean isMeeting(BoundingBox piece, ChunkPos chunk) {
        return piece.minX() <= chunk.getMaxBlockX() && piece.maxX() >= chunk.getMinBlockX()
                && piece.minZ() <= chunk.getMaxBlockZ() && piece.maxZ() >= chunk.getMinBlockZ();
    }

    // mc/26.3: the fillbiome resolvers of 1.21 to 26.3 read quarts.
    public static int pieceIndexAt(List<BoundingBox> pieces, int quartX, int quartY, int quartZ) {
        return pieceIndexAtBlock(pieces, QuartPos.toBlock(quartX), QuartPos.toBlock(quartY), QuartPos.toBlock(quartZ));
    }

    // mc/26.4: its fillbiome resolver reads blocks, not quarts.
    public static int pieceIndexAtBlock(List<BoundingBox> pieces, int blockX, int blockY, int blockZ) {
        for (int index = 0; index < pieces.size(); index++) {
            if (pieces.get(index).isInside(blockX, blockY, blockZ)) {
                return index;
            }
        }

        return FIRST_PIECE;
    }

    private RegionBiomeFill() {
    }
}
