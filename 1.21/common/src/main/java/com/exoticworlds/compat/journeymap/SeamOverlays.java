package com.exoticworlds.compat.journeymap;

import java.util.ArrayList;
import java.util.List;

import org.slf4j.Logger;

import com.exoticworlds.compat.map.AxisCopies;
import com.exoticworlds.ExoticWorlds;
import com.exoticworlds.core.fold.WorldFold;
import com.mojang.logging.LogUtils;

import journeymap.api.v2.client.display.PolygonOverlay;
import journeymap.api.v2.client.model.MapPolygon;
import journeymap.api.v2.client.model.ShapeProperties;
import journeymap.api.v2.client.display.Context;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

public final class SeamOverlays {
    private static final Logger LOGGER = LogUtils.getLogger();

    private static final int STROKE_RGB = 0xFFFFFF;
    private static final float STROKE_OPACITY = 0.35f;
    private static final float STROKE_WIDTH = 1.5f;

    // One strip per looped axis, at the world's own seam: the copies the map draws repeat it on every other lap.
    public static List<PolygonOverlay> build(ResourceKey<Level> dimension, WorldFold fold) {
        AxisCopies x = AxisCopies.of(fold, Direction.Axis.X);
        AxisCopies z = AxisCopies.of(fold, Direction.Axis.Z);
        int[] spanX = span(x);
        int[] spanZ = span(z);
        List<PolygonOverlay> overlays = new ArrayList<>(2);
        if (x.isLooped()) {
            overlays.add(line(dimension, x.getMin(), spanZ[0], x.getMin() + 1, spanZ[1]));
        }

        if (z.isLooped()) {
            overlays.add(line(dimension, spanX[0], z.getMin(), spanX[1], z.getMin() + 1));
        }

        LOGGER.info("[ew/jm-compat] seam_overlays dim={} {} {} overlays={}",
                dimension.location(), describe("x", x), describe("z", z), overlays.size());
        return overlays;
    }

    private static int[] span(AxisCopies copies) {
        if (!copies.isLooped()) {
            return new int[] {-Level.MAX_LEVEL_SIZE, Level.MAX_LEVEL_SIZE};
        }

        return new int[] {copies.getMin(), copies.getMax()};
    }

    private static String describe(String axis, AxisCopies copies) {
        if (!copies.isLooped()) {
            return axis + "_loops=false";
        }

        return axis + "_loops=true " + axis + "_min=" + copies.getMin() + " " + axis + "_width_blocks=" + copies.getWidth();
    }

    private static PolygonOverlay line(ResourceKey<Level> dimension, int minX, int minZ, int maxX, int maxZ) {
        ShapeProperties properties = new ShapeProperties()
                .setStrokeColor(STROKE_RGB)
                .setStrokeOpacity(STROKE_OPACITY)
                .setStrokeWidth(STROKE_WIDTH)
                .setFillOpacity(0.0f);
        MapPolygon strip = new MapPolygon(
                new BlockPos(minX, 0, minZ),
                new BlockPos(minX, 0, maxZ),
                new BlockPos(maxX, 0, maxZ),
                new BlockPos(maxX, 0, minZ));

        PolygonOverlay overlay = new PolygonOverlay(ExoticWorlds.MODID, dimension, properties, strip);
        overlay.setOverlayGroupName("World seam");
        overlay.setActiveUIs(Context.UI.Fullscreen);
        return overlay;
    }

    private SeamOverlays() {
    }
}
