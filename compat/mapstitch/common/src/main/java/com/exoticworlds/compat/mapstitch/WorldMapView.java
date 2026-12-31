package com.exoticworlds.compat.mapstitch;

import java.util.List;

import org.jspecify.annotations.Nullable;

import com.exoticworlds.compat.map.AxisCopies;
import com.exoticworlds.compat.map.ClientFolds;
import com.exoticworlds.compat.map.FullscreenZoomFloor;
import com.exoticworlds.compat.map.MapCopies;
import com.exoticworlds.compat.map.WorldCopies;
import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.engine.fold.NearestCopy;

import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public record WorldMapView(@Nullable WorldFold fold, MapCopies mode) {
    public static final int MAP_PIXELS = 128;

    static final int MIN_ZOOM_LEVEL = -2;
    static final int MAX_ZOOM_LEVEL = 1;

    public record Span(int min, int max) {
    }

    public static WorldMapView of(@Nullable WorldFold fold) {
        return new WorldMapView(fold, MapCopies.of(fold));
    }

    public boolean isSingle() {
        return this.fold != null && this.mode == MapCopies.SINGLE;
    }

    public Vec3 canonical(double x, double z) {
        return ClientFolds.fold(this.fold, x, z);
    }

    public Vec3 seat(Vec3 camera, double x, double z) {
        return isSingle() || WorldCopies.isDrawnOnce(this.fold)
                ? canonical(x, z)
                : NearestCopy.toward(this.fold, new Vec3(camera.x, 0.0, camera.z), new Vec3(x, 0.0, z));
    }

    public Vec3 opened(Vec3 camera) {
        return WorldCopies.isDrawnOnce(this.fold) ? camera : canonical(camera.x, camera.z);
    }

    public Vec3 centered(Vec3 before, Vec3 target) {
        return seat(before, target.x, target.z);
    }

    public Vec3 held(Vec3 camera, double halfX, double halfZ) {
        return isSingle()
                ? new Vec3(axis(Direction.Axis.X).clampView(camera.x, halfX), 0.0,
                        axis(Direction.Axis.Z).clampView(camera.z, halfZ))
                : camera;
    }

    public Vec3 labelPoint(double x, double z) {
        return WorldCopies.isDrawnOnce(this.fold) ? new Vec3(x, 0.0, z) : canonical(x, z);
    }

    public int zoomLevelFloor(int scale, int widthPixels, int heightPixels) {
        return Math.max(zoomLevelFloor(axis(Direction.Axis.X), scale, widthPixels),
                zoomLevelFloor(axis(Direction.Axis.Z), scale, heightPixels));
    }

    private int zoomLevelFloor(AxisCopies axis, int scale, int windowPixels) {
        int level = MIN_ZOOM_LEVEL;
        if (!axis.isLooped()) {
            return level;
        }

        int minPixels = isSingle() ? windowPixels : FullscreenZoomFloor.MIN_WORLD_PIXELS;
        while (level < MAX_ZOOM_LEVEL && Math.scalb((double) axis.getWidth(), level - scale) < minPixels) {
            level++;
        }

        return level;
    }

    public List<WorldCopies.Copy> copies(Vec3 camera, double halfX, double halfZ, int mapBlocks) {
        int pastEdge = mapBlocks / 2;
        return WorldCopies.meeting(this.fold, Mth.floor(camera.x - halfX) - pastEdge, Mth.floor(camera.z - halfZ) - pastEdge,
                Mth.ceil(camera.x + halfX) + pastEdge, Mth.ceil(camera.z + halfZ) + pastEdge);
    }

    public Span tilePixels(Direction.Axis axis, int tileMin, int mapBlocks) {
        AxisCopies copies = axis(axis);
        if (!isSingle() || !copies.isLooped()) {
            return new Span(0, MAP_PIXELS);
        }

        int blocksPerPixel = mapBlocks / MAP_PIXELS;
        return new Span(Math.clamp(Math.floorDiv(copies.getMin() - tileMin, blocksPerPixel), 0, MAP_PIXELS),
                Math.clamp(Math.ceilDiv(copies.getMax() - tileMin, blocksPerPixel), 0, MAP_PIXELS));
    }

    public Span blocks(Direction.Axis axis, double windowMin, double windowMax) {
        AxisCopies copies = axis(axis);
        int min = Mth.floor(windowMin);
        int max = Mth.ceil(windowMax);
        return isSingle() ? new Span(copies.clipMin(min), Math.max(copies.clipMin(min), copies.clipMax(max)))
                : new Span(min, max);
    }

    private AxisCopies axis(Direction.Axis axis) {
        return AxisCopies.of(this.fold, axis);
    }
}
