package com.exoticworlds.compat.embersatlas;

import java.util.List;

import com.exoticworlds.compat.map.WorldCopies;

import net.minecraft.util.Mth;

public final class DrawnLand {
    private static final int LOADED_MARGIN_REGIONS = 1;
    private static final float BLENDED_INSET_TEXELS = 0.5F;
    private static final float MINIFIED_INSET_TEXELS = 1.0F;

    private static List<LandPass> lastPasses = List.of();

    private final LandPass pass;
    private final WorldMapFrame view;
    private final boolean isMinified;
    private final boolean isLast;
    private boolean isBlended;

    public DrawnLand(LandPass pass, WorldMapFrame view, boolean isMinified, boolean isLast) {
        this.pass = pass;
        this.view = view;
        this.isMinified = isMinified;
        this.isLast = isLast;
    }

    public static void remember(List<LandPass> passes) {
        lastPasses = passes;
    }

    public static boolean isRemembered(int regionX, int regionZ) {
        for (LandPass pass : lastPasses) {
            if (pass.isTouchingRegion(regionX, regionZ, LOADED_MARGIN_REGIONS)) {
                return true;
            }
        }

        return false;
    }

    public LandPass pass() {
        return this.pass;
    }

    public WorldMapFrame view() {
        return this.view;
    }

    public boolean isLast() {
        return this.isLast;
    }

    public void startBlending() {
        this.isBlended = true;
    }

    public LandQuad quad(float left, float top, int size, float textureLeft, float textureTop, float textureSize) {
        return new LandQuad(this, left, top, size, textureLeft, textureTop, textureSize);
    }

    float getInsetTexels() {
        if (this.isMinified) {
            return MINIFIED_INSET_TEXELS;
        }

        return this.isBlended ? BLENDED_INSET_TEXELS : 0.0F;
    }

    float offsetX(int copy) {
        return (float) (this.pass.getCenterX() + this.pass.getCopies().get(copy).dx() - this.view.centerX());
    }

    float offsetZ(int copy) {
        return (float) (this.pass.getCenterZ() + this.pass.getCopies().get(copy).dz() - this.view.centerZ());
    }

    boolean isShowing(float minX, float minZ, float maxX, float maxZ) {
        return maxX >= -this.view.halfWidth() && minX <= this.view.halfWidth()
                && maxZ >= -this.view.halfHeight() && minZ <= this.view.halfHeight();
    }

    public boolean isShowing(WorldCopies.Copy copy, int minX, int minZ, int size) {
        return this.view.isShowing(minX + copy.dx(), minZ + copy.dz(), minX + copy.dx() + (double) size,
                minZ + copy.dz() + (double) size);
    }

    public float clampX(float x, double cameraX) {
        return Mth.clamp(x, (float) (this.pass.getMinX() - cameraX), (float) (this.pass.getMaxX() - cameraX));
    }

    public float clampZ(float z, double cameraZ) {
        return Mth.clamp(z, (float) (this.pass.getMinZ() - cameraZ), (float) (this.pass.getMaxZ() - cameraZ));
    }
}
