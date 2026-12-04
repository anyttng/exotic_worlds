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

    public static int pieceIndexAt(List<BoundingBox> pieces, int quartX, int quartY, int quartZ) {
        int blockX = QuartPos.toBlock(quartX);
        int blockY = QuartPos.toBlock(quartY);
        int blockZ = QuartPos.toBlock(quartZ);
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
