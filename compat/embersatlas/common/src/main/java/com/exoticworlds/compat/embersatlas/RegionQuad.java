package com.exoticworlds.compat.embersatlas;

import com.exoticworlds.compat.map.WorldCopies;

public record RegionQuad(int minX, int minZ, int maxX, int maxZ) {
    private static final int REGION_BLOCKS = EmbersAtlasFold.REGION_BLOCKS;
    private static final float HALF_TEXEL_BLOCKS = 0.5F;

    public static RegionQuad of(WorldCopies.Piece piece, int regionX, int regionZ) {
        return new RegionQuad(
                Math.max(piece.minX() - regionX * REGION_BLOCKS, 0),
                Math.max(piece.minZ() - regionZ * REGION_BLOCKS, 0),
                Math.min(piece.maxX() - regionX * REGION_BLOCKS, REGION_BLOCKS),
                Math.min(piece.maxZ() - regionZ * REGION_BLOCKS, REGION_BLOCKS));
    }

    public float textureU(float corner, boolean isBlended) {
        return texture(corner, this.minX, this.maxX, isBlended);
    }

    public float textureV(float corner, boolean isBlended) {
        return texture(corner, this.minZ, this.maxZ, isBlended);
    }

    private static float texture(float corner, int min, int max, boolean isBlended) {
        float inset = isBlended ? HALF_TEXEL_BLOCKS : 0.0F;
        if (corner == 0.0F) {
            return min == 0 ? 0.0F : (min + inset) / REGION_BLOCKS;
        }

        return max == REGION_BLOCKS ? 1.0F : (max - inset) / REGION_BLOCKS;
    }
}
