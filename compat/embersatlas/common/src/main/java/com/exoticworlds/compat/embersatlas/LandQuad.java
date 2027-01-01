package com.exoticworlds.compat.embersatlas;

import org.joml.Matrix4f;

import com.mojang.blaze3d.vertex.VertexConsumer;

public final class LandQuad {
    private static final float TEXTURE_TEXELS = 512.0F;

    private final DrawnLand land;
    private final float left;
    private final float top;
    private final float textureLeft;
    private final float textureTop;
    private final float west;
    private final float north;
    private final float east;
    private final float south;
    private final float textureWest;
    private final float textureNorth;
    private final float textureEast;
    private final float textureSouth;

    LandQuad(DrawnLand land, float left, float top, int size, float textureLeft, float textureTop,
            float textureSize) {
        float halfWidth = (land.pass().getMaxX() - land.pass().getMinX()) / 2.0F;
        float halfHeight = (land.pass().getMaxZ() - land.pass().getMinZ()) / 2.0F;
        float inset = land.getInsetTexels() / TEXTURE_TEXELS;
        this.land = land;
        this.left = left;
        this.top = top;
        this.textureLeft = textureLeft;
        this.textureTop = textureTop;
        this.west = Math.max(left, -halfWidth);
        this.north = Math.max(top, -halfHeight);
        this.east = Math.max(this.west, Math.min(left + size, halfWidth));
        this.south = Math.max(this.north, Math.min(top + size, halfHeight));
        this.textureWest = textureLeft + textureSize * (this.west - left) / size + (this.west > left ? inset : 0.0F);
        this.textureNorth = textureTop + textureSize * (this.north - top) / size + (this.north > top ? inset : 0.0F);
        this.textureEast = textureLeft + textureSize * (this.east - left) / size
                - (this.east < left + size ? inset : 0.0F);
        this.textureSouth = textureTop + textureSize * (this.south - top) / size
                - (this.south < top + size ? inset : 0.0F);
    }

    public float cornerX(float corner) {
        return (corner == this.left ? this.west : this.east) + this.land.offsetX(0);
    }

    public float cornerZ(float corner) {
        return (corner == this.top ? this.north : this.south) + this.land.offsetZ(0);
    }

    public float textureU(float corner) {
        return corner == this.textureLeft ? this.textureWest : this.textureEast;
    }

    public float textureV(float corner) {
        return corner == this.textureTop ? this.textureNorth : this.textureSouth;
    }

    public void addOtherCopies(VertexConsumer buffer, Matrix4f matrix) {
        for (int i = 1; i < this.land.pass().getCopies().size(); i++) {
            float x0 = this.west + this.land.offsetX(i);
            float z0 = this.north + this.land.offsetZ(i);
            float x1 = this.east + this.land.offsetX(i);
            float z1 = this.south + this.land.offsetZ(i);
            if (this.land.isShowing(x0, z0, x1, z1)) {
                buffer.addVertex(matrix, x0, z0, 0.0F).setUv(this.textureWest, this.textureNorth);
                buffer.addVertex(matrix, x0, z1, 0.0F).setUv(this.textureWest, this.textureSouth);
                buffer.addVertex(matrix, x1, z1, 0.0F).setUv(this.textureEast, this.textureSouth);
                buffer.addVertex(matrix, x1, z0, 0.0F).setUv(this.textureEast, this.textureNorth);
            }
        }
    }
}
