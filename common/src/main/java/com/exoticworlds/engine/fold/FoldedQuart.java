package com.exoticworlds.engine.fold;

import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.fold.transform.FoldOrientation;

import net.minecraft.core.BlockPos;
import net.minecraft.core.QuartPos;

public final class FoldedQuart {
    private static final double BLOCK_IN_QUARTS = 1.0 / QuartPos.SIZE;

    public static long fold(WorldFold fold, int quartX, int quartY, int quartZ) {
        long folded = fold.foldBlockNode(
                BlockPos.asLong(QuartPos.toBlock(quartX), QuartPos.toBlock(quartY), QuartPos.toBlock(quartZ)));
        return BlockPos.asLong(QuartPos.fromBlock(BlockPos.getX(folded)), quartY,
                QuartPos.fromBlock(BlockPos.getZ(folded)));
    }

    public static FoldOrientation orientation(WorldFold fold, int quartX, int quartY, int quartZ) {
        if (fold.isPreservingLocalIndices()) {
            return FoldOrientation.IDENTITY;
        }

        return fold.foldOriented(
                new BlockPos(QuartPos.toBlock(quartX), QuartPos.toBlock(quartY), QuartPos.toBlock(quartZ)))
                .orientation();
    }

    public static double distanceX(FoldOrientation orientation, double distanceX, double distanceZ) {
        return turned(orientation.isXFlipped(), orientation.isSwappingAxes() ? distanceZ : distanceX);
    }

    public static double distanceZ(FoldOrientation orientation, double distanceX, double distanceZ) {
        return turned(orientation.isZFlipped(), orientation.isSwappingAxes() ? distanceX : distanceZ);
    }

    private static double turned(boolean isFlipped, double distance) {
        return isFlipped ? -distance - BLOCK_IN_QUARTS : distance;
    }

    // mc/26.4: stores a folded corner's fiddle in the frame the chunk bakes its biomes in.
    public static double fiddleX(FoldOrientation orientation, double fiddleX, double fiddleZ) {
        return orientation.isSwappingAxes()
                ? turnedBack(orientation.isZFlipped(), fiddleZ)
                : turnedBack(orientation.isXFlipped(), fiddleX);
    }

    // mc/26.4: stores a folded corner's fiddle in the frame the chunk bakes its biomes in.
    public static double fiddleZ(FoldOrientation orientation, double fiddleX, double fiddleZ) {
        return orientation.isSwappingAxes()
                ? turnedBack(orientation.isXFlipped(), fiddleX)
                : turnedBack(orientation.isZFlipped(), fiddleZ);
    }

    private static double turnedBack(boolean isFlipped, double fiddle) {
        return isFlipped ? BLOCK_IN_QUARTS - fiddle : fiddle;
    }

    public static int x(long quartNode) {
        return BlockPos.getX(quartNode);
    }

    public static int z(long quartNode) {
        return BlockPos.getZ(quartNode);
    }

    private FoldedQuart() {
    }
}
