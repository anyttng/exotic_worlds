package com.exoticworlds.compat.ftbchunks;

import com.exoticworlds.compat.map.AxisCopies;
import com.exoticworlds.compat.map.FullscreenZoomFloor;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.core.world.CoordinateConstants;

import net.minecraft.core.Direction;

public final class FtbChunksZoomFloor {
    private static final int ZOOM_BLOCKS = 256;

    private static final int MAX_ZOOM = 1_024;

    public static int zoom(WorldFold fold) {
        int floor = 0;
        for (Direction.Axis axis : CoordinateConstants.HORIZONTAL_AXES) {
            AxisCopies copies = AxisCopies.of(fold, axis);
            if (copies.isLooped()) {
                floor = Math.max(floor, zoom(copies.getWidth()));
            }
        }

        return floor;
    }

    public static int coverZoom(WorldFold fold, int windowWidthPixels, int windowHeightPixels) {
        int floor = 0;
        for (Direction.Axis axis : CoordinateConstants.HORIZONTAL_AXES) {
            AxisCopies copies = AxisCopies.of(fold, axis);
            if (copies.isLooped()) {
                floor = Math.max(floor, coverZoom(copies.getWidth(),
                        FullscreenZoomFloor.windowSidePixels(axis, windowWidthPixels, windowHeightPixels)));
            }
        }

        return floor;
    }

    static int coverZoom(int widthBlocks, int windowPixels) {
        return Math.min(Math.ceilDiv(windowPixels * ZOOM_BLOCKS, widthBlocks), MAX_ZOOM);
    }

    static int zoom(int widthBlocks) {
        return Math.ceilDiv(FullscreenZoomFloor.MIN_WORLD_PIXELS * ZOOM_BLOCKS, widthBlocks);
    }

    private FtbChunksZoomFloor() {
    }
}
