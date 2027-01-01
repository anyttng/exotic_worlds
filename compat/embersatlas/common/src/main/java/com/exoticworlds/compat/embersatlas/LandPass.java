package com.exoticworlds.compat.embersatlas;

import java.util.ArrayList;
import java.util.List;

import org.jspecify.annotations.Nullable;

import com.exoticworlds.compat.map.WorldCopies;

import net.minecraft.util.Mth;

public final class LandPass {
    private static final double EDGE_GAP_BLOCKS = 0.25;

    private final List<WorldCopies.Copy> copies = new ArrayList<>();
    private int minX;
    private int minZ;
    private int maxX;
    private int maxZ;

    private LandPass(WorldCopies.Piece piece) {
        this.minX = piece.minX();
        this.minZ = piece.minZ();
        this.maxX = piece.maxX();
        this.maxZ = piece.maxZ();
        this.copies.add(piece.copy());
    }

    public static List<LandPass> of(List<WorldCopies.Piece> pieces) {
        List<LandPass> passes = new ArrayList<>();
        for (WorldCopies.Piece piece : pieces) {
            LandPass joined = new LandPass(piece);
            LandPass met = takeOverlapping(passes, joined);
            while (met != null) {
                met.join(joined);
                joined = met;
                met = takeOverlapping(passes, joined);
            }

            passes.add(joined);
        }

        return passes;
    }

    private static @Nullable LandPass takeOverlapping(List<LandPass> passes, LandPass with) {
        for (int i = 0; i < passes.size(); i++) {
            LandPass pass = passes.get(i);
            if (pass.minX < with.maxX && with.minX < pass.maxX && pass.minZ < with.maxZ && with.minZ < pass.maxZ) {
                return passes.remove(i);
            }
        }

        return null;
    }

    private void join(LandPass other) {
        this.minX = Math.min(this.minX, other.minX);
        this.minZ = Math.min(this.minZ, other.minZ);
        this.maxX = Math.max(this.maxX, other.maxX);
        this.maxZ = Math.max(this.maxZ, other.maxZ);
        this.copies.addAll(other.copies);
    }

    public List<WorldCopies.Copy> getCopies() {
        return this.copies;
    }

    public int getMinX() {
        return this.minX;
    }

    public int getMinZ() {
        return this.minZ;
    }

    public int getMaxX() {
        return this.maxX;
    }

    public int getMaxZ() {
        return this.maxZ;
    }

    public double getCenterX() {
        return (this.minX + this.maxX) / 2.0;
    }

    public double getCenterZ() {
        return (this.minZ + this.maxZ) / 2.0;
    }

    public double getHalfWidth() {
        return (this.maxX - this.minX) / 2.0 - EDGE_GAP_BLOCKS;
    }

    public double getHalfHeight() {
        return (this.maxZ - this.minZ) / 2.0 - EDGE_GAP_BLOCKS;
    }

    public boolean isTouchingRegion(int regionX, int regionZ, int marginRegions) {
        return regionX >= EmbersAtlasFold.regionOfBlock(this.minX) - marginRegions
                && regionX <= EmbersAtlasFold.regionOfBlock(this.maxX - 1) + marginRegions
                && regionZ >= EmbersAtlasFold.regionOfBlock(this.minZ) - marginRegions
                && regionZ <= EmbersAtlasFold.regionOfBlock(this.maxZ - 1) + marginRegions;
    }

    public Focus focusNear(double blockX, double blockZ) {
        Focus nearest = new Focus(getCenterX(), getCenterZ());
        double nearestSqr = Double.MAX_VALUE;
        for (WorldCopies.Copy copy : this.copies) {
            double wantedX = blockX - copy.dx();
            double wantedZ = blockZ - copy.dz();
            double x = Mth.clamp(wantedX, this.minX, this.maxX - 1.0);
            double z = Mth.clamp(wantedZ, this.minZ, this.maxZ - 1.0);
            double sqr = Mth.square(x - wantedX) + Mth.square(z - wantedZ);
            if (sqr < nearestSqr) {
                nearestSqr = sqr;
                nearest = new Focus(x, z);
            }
        }

        return nearest;
    }

    public record Focus(double x, double z) {
    }
}
