package com.exoticworlds.compat.embersatlas;

import java.util.List;

import com.exoticworlds.compat.map.MapCopies;
import com.exoticworlds.compat.map.WorldCopies;
import com.exoticworlds.core.fold.WorldFold;

import net.minecraft.util.Mth;

public record WorldMapFrame(double centerX, double centerZ, double halfWidth, double halfHeight) {
    public static WorldMapFrame of(double centerX, double centerZ, int windowWidth, int windowHeight, float zoom) {
        return new WorldMapFrame(centerX, centerZ, windowWidth / 2.0 / zoom, windowHeight / 2.0 / zoom);
    }

    public WorldMapFrame widened(double marginBlocks) {
        return new WorldMapFrame(this.centerX, this.centerZ, this.halfWidth + marginBlocks,
                this.halfHeight + marginBlocks);
    }

    public int getMinX() {
        return Mth.floor(this.centerX - this.halfWidth);
    }

    public int getMinZ() {
        return Mth.floor(this.centerZ - this.halfHeight);
    }

    public int getMaxX() {
        return Mth.ceil(this.centerX + this.halfWidth);
    }

    public int getMaxZ() {
        return Mth.ceil(this.centerZ + this.halfHeight);
    }

    public boolean isShowing(double minX, double minZ, double maxX, double maxZ) {
        return maxX >= this.centerX - this.halfWidth && minX <= this.centerX + this.halfWidth
                && maxZ >= this.centerZ - this.halfHeight && minZ <= this.centerZ + this.halfHeight;
    }

    public List<WorldCopies.Piece> getPieces(WorldFold fold, MapCopies copies) {
        List<WorldCopies.Piece> pieces = WorldCopies.pieces(fold, getMinX(), getMinZ(), getMaxX(), getMaxZ());
        if (copies == MapCopies.REPEATED) {
            return pieces;
        }

        WorldCopies.Copy shown = EmbersAtlasFold.copyAt(fold, this.centerX, this.centerZ);
        return pieces.stream().filter(piece -> piece.copy().equals(shown)).toList();
    }

    public List<WorldCopies.Copy> getCopies(WorldFold fold, MapCopies copies) {
        return getPieces(fold, copies).stream().map(WorldCopies.Piece::copy).toList();
    }
}
