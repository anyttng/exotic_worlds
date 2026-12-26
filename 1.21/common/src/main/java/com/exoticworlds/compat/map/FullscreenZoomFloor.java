package com.exoticworlds.compat.map;

import com.exoticworlds.core.world.CoordinateConstants;
import com.exoticworlds.core.fold.WorldFold;

import net.minecraft.core.Direction;
import net.minecraft.util.Mth;

public final class FullscreenZoomFloor {
    public static final int MIN_WORLD_PIXELS = 64;

    public static final int JOURNEYMAP_REGION_BLOCKS = 512;
    private static final int FTBCHUNKS_ZOOM_BLOCKS = 256;

    public static final int JOURNEYMAP_MAX_ZOOM = 16_384;

    public static final int FTBCHUNKS_MAX_ZOOM = 1_024;

    private interface PerLoopedAxis {
        double of(Direction.Axis axis, int widthBlocks);
    }

    public static int journeyMapZoom(WorldFold fold) {
        return (int) maxOverLoopedAxes(fold, (axis, widthBlocks) -> journeyMapZoom(widthBlocks));
    }

    public static double xaeroScale(WorldFold fold, double scaleMultiplier) {
        return maxOverLoopedAxes(fold, (axis, widthBlocks) -> xaeroScale(widthBlocks, scaleMultiplier));
    }

    public static int ftbChunksZoom(WorldFold fold) {
        return (int) maxOverLoopedAxes(fold, (axis, widthBlocks) -> ftbChunksZoom(widthBlocks));
    }

    public static int journeyMapCoverZoom(WorldFold fold, int windowWidthPixels, int windowHeightPixels) {
        return (int) maxOverLoopedAxes(fold,
                (axis, widthBlocks) -> journeyMapCoverZoom(widthBlocks, windowSidePixels(axis, windowWidthPixels, windowHeightPixels)));
    }

    public static int ftbChunksCoverZoom(WorldFold fold, int windowWidthPixels, int windowHeightPixels) {
        return (int) maxOverLoopedAxes(fold,
                (axis, widthBlocks) -> ftbChunksCoverZoom(widthBlocks, windowSidePixels(axis, windowWidthPixels, windowHeightPixels)));
    }

    public static double xaeroCoverScale(WorldFold fold, double scaleMultiplier, int windowWidthPixels, int windowHeightPixels) {
        return maxOverLoopedAxes(fold,
                (axis, widthBlocks) -> xaeroCoverScale(widthBlocks, scaleMultiplier, windowSidePixels(axis, windowWidthPixels, windowHeightPixels)));
    }

    // mc/26.2: Simple Atlas holds its SINGLE view at this zoom.
    public static float simpleAtlasCoverZoom(WorldFold fold, float viewWidthPixels, float viewHeightPixels, int blocksPerTile,
            float tilePixels) {
        return (float) maxOverLoopedAxes(fold, (axis, widthBlocks) -> simpleAtlasCoverZoom(widthBlocks,
                windowSidePixels(axis, viewWidthPixels, viewHeightPixels), blocksPerTile, tilePixels));
    }

    public static float atlasZoom(WorldFold fold, float viewWidthPixels, int mapBlocks) {
        return (float) minOverLoopedAxes(fold,
                (axis, widthBlocks) -> atlasZoom(widthBlocks, viewWidthPixels, mapBlocks));
    }

    public static float atlasCoverZoom(WorldFold fold, float viewWidthPixels, float viewHeightPixels,
            int mapBlocks) {
        return (float) minOverLoopedAxes(fold, (axis, widthBlocks) -> atlasCoverZoom(widthBlocks, viewWidthPixels,
                windowSidePixels(axis, viewWidthPixels, viewHeightPixels), mapBlocks));
    }

    public static float ultraTerraForgedZoom(WorldFold fold, int widgetPixels, int previewPixels) {
        return (float) minOverLoopedAxes(fold,
                (axis, widthBlocks) -> ultraTerraForgedZoom(widthBlocks, widgetPixels, previewPixels));
    }

    public static float ultraTerraForgedCoverZoom(WorldFold fold, int previewPixels) {
        return (float) minOverLoopedAxes(fold,
                (axis, widthBlocks) -> ultraTerraForgedCoverZoom(widthBlocks, previewPixels));
    }

    private static double maxOverLoopedAxes(WorldFold fold, PerLoopedAxis floorOf) {
        double floor = 0.0;
        for (Direction.Axis axis : CoordinateConstants.HORIZONTAL_AXES) {
            AxisCopies copies = AxisCopies.of(fold, axis);
            if (copies.isLooped()) {
                floor = Math.max(floor, floorOf.of(axis, copies.getWidth()));
            }
        }

        return floor;
    }

    private static double minOverLoopedAxes(WorldFold fold, PerLoopedAxis ceilingOf) {
        double ceiling = Double.MAX_VALUE;
        for (Direction.Axis axis : CoordinateConstants.HORIZONTAL_AXES) {
            AxisCopies copies = AxisCopies.of(fold, axis);
            if (copies.isLooped()) {
                ceiling = Math.min(ceiling, ceilingOf.of(axis, copies.getWidth()));
            }
        }

        return ceiling;
    }

    public static int journeyMapSeatedZoom(int zoom, int floor, MapCopies copies) {
        if (zoom >= floor) {
            return zoom;
        }

        return copies == MapCopies.SINGLE ? floor : Mth.smallestEncompassingPowerOfTwo(floor);
    }

    static int journeyMapCoverZoom(int widthBlocks, int windowPixels) {
        return Math.min(Math.ceilDiv(windowPixels * JOURNEYMAP_REGION_BLOCKS, widthBlocks), JOURNEYMAP_MAX_ZOOM);
    }

    static int ftbChunksCoverZoom(int widthBlocks, int windowPixels) {
        return Math.min(Math.ceilDiv(windowPixels * FTBCHUNKS_ZOOM_BLOCKS, widthBlocks), FTBCHUNKS_MAX_ZOOM);
    }

    static double xaeroCoverScale(int widthBlocks, double scaleMultiplier, int windowPixels) {
        return windowPixels / (widthBlocks * scaleMultiplier);
    }

    static float simpleAtlasCoverZoom(int widthBlocks, float viewPixels, int blocksPerTile, float tilePixels) {
        return viewPixels * blocksPerTile / (tilePixels * widthBlocks);
    }

    static float atlasZoom(int widthBlocks, float viewWidthPixels, int mapBlocks) {
        return widthBlocks * viewWidthPixels / (MIN_WORLD_PIXELS * mapBlocks);
    }

    static float atlasCoverZoom(int widthBlocks, float viewWidthPixels, float sidePixels, int mapBlocks) {
        return widthBlocks * viewWidthPixels / (sidePixels * mapBlocks);
    }

    static double ultraTerraForgedZoom(int widthBlocks, int widgetPixels, int previewPixels) {
        return (double) widthBlocks * widgetPixels / ((double) previewPixels * MIN_WORLD_PIXELS);
    }

    static double ultraTerraForgedCoverZoom(int widthBlocks, int previewPixels) {
        return (double) widthBlocks / previewPixels;
    }

    private static int windowSidePixels(Direction.Axis axis, int windowWidthPixels, int windowHeightPixels) {
        return axis == Direction.Axis.X ? windowWidthPixels : windowHeightPixels;
    }

    private static float windowSidePixels(Direction.Axis axis, float windowWidthPixels, float windowHeightPixels) {
        return axis == Direction.Axis.X ? windowWidthPixels : windowHeightPixels;
    }

    static int journeyMapZoom(int widthBlocks) {
        return Math.ceilDiv(MIN_WORLD_PIXELS * JOURNEYMAP_REGION_BLOCKS, widthBlocks);
    }

    static int ftbChunksZoom(int widthBlocks) {
        return Math.ceilDiv(MIN_WORLD_PIXELS * FTBCHUNKS_ZOOM_BLOCKS, widthBlocks);
    }

    static double xaeroScale(int widthBlocks, double scaleMultiplier) {
        return MIN_WORLD_PIXELS / (widthBlocks * scaleMultiplier);
    }

    private FullscreenZoomFloor() {
    }
}
