package com.exoticworlds.compat.worldgen.terraforged;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.Direction;

public record SiteLattice(double xLap, double zLap, double skew, float spacing, int xCells, int zCells, float xSpacing,
        float zSpacing) {
    private static final double SEAT_REACH = 4.0;

    public interface Corner {
        float at(int cellX, int cellZ);
    }

    public record Seat(int cellX, int cellZ, float x, float z) {
    }

    public static @Nullable SiteLattice getBound(float spacing) {
        RtfLap.Frame frame = RtfLap.getBoundFrame();
        return frame == null ? null : over(frame.lap(Direction.Axis.X), frame.lap(Direction.Axis.Z),
                frame.getEntrySkew(), spacing);
    }

    public static SiteLattice over(double xLap, double zLap, double skew, float spacing) {
        boolean isTorus = xLap != RtfLap.OPEN && zLap != RtfLap.OPEN;
        int xCells = RtfLap.cellsOver(xLap, 1.0 / spacing, isTorus);
        int zCells = RtfLap.cellsOver(zLap, 1.0 / spacing, isTorus);
        float xSpacing = snapped(xLap, xCells, spacing);
        float zSpacing = snapped(zLap, zCells, spacing);
        return new SiteLattice(xLap, zLap, skew, spacing, xCells, zCells,
                xCells == RtfLap.NO_PERIOD ? zSpacing : xSpacing, zCells == RtfLap.NO_PERIOD ? xSpacing : zSpacing);
    }

    public static float spacingOn(float spacing, Direction.Axis axis) {
        SiteLattice lattice = getBound(spacing);
        return lattice == null ? spacing : lattice.getSpacing(axis);
    }

    public static float sharedOn(float spacing) {
        SiteLattice lattice = getBound(spacing);
        return lattice == null ? spacing : lattice.getShared();
    }

    public static float scaledOn(float length, float spacing) {
        SiteLattice lattice = getBound(spacing);
        return lattice == null ? length : length * lattice.scale();
    }

    public float getSpacing(Direction.Axis axis) {
        return axis == Direction.Axis.X ? this.xSpacing : this.zSpacing;
    }

    public float getShared() {
        return Math.min(this.xSpacing, this.zSpacing);
    }

    public float scale() {
        return getShared() / this.spacing;
    }

    public int cellX(float x) {
        return this.xCells == RtfLap.NO_PERIOD ? (int) Math.floor(x / this.xSpacing) : lapCell(x, this.xCells, this.xLap);
    }

    public int cellZ(float z) {
        return this.zCells == RtfLap.NO_PERIOD ? (int) Math.floor(z / this.zSpacing) : lapCell(z, this.zCells, this.zLap);
    }

    // A window row past the Z seam is the canonical row moved by the skew, so its columns are counted from the moved point.
    public int copyX(int cellX, int cellZ, int pointCellX, float x) {
        int laps = zLaps(cellZ);
        if (laps == 0) {
            return cellX;
        }

        double moved = x - laps * this.skew;
        int column = this.xCells == RtfLap.NO_PERIOD
                ? (int) Math.floor(moved / this.xSpacing)
                : lapCell(moved, this.xCells, this.xLap);
        return column + cellX - pointCellX;
    }

    public int canonicalX(int copyX) {
        return foldX(copyX);
    }

    public int canonicalZ(int copyZ) {
        return this.zCells == RtfLap.NO_PERIOD ? copyZ : Math.floorMod(copyZ, this.zCells);
    }

    public float seatX(float x, int copyX, int copyZ) {
        if (this.xCells == RtfLap.NO_PERIOD && this.skew == RtfLap.NO_SKEW) {
            return x;
        }

        int xLaps = this.xCells == RtfLap.NO_PERIOD ? 0 : Math.floorDiv(copyX, this.xCells);
        return (float) (onSeatStep(x) + xLaps * this.xLap + zLaps(copyZ) * this.skew);
    }

    public int shiftX(int copyX, int copyZ) {
        int xLaps = this.xCells == RtfLap.NO_PERIOD ? 0 : Math.floorDiv(copyX, this.xCells);
        return (int) Math.rint(xLaps * this.xLap + zLaps(copyZ) * this.skew);
    }

    public int shiftZ(int copyZ) {
        return (int) Math.rint(zLaps(copyZ) * this.zLap);
    }

    public float seatZ(float z, int copyZ) {
        return this.zCells == RtfLap.NO_PERIOD ? z : (float) (onSeatStep(z) + zLaps(copyZ) * this.zLap);
    }

    public Seat seat(int cellX, int cellZ, int pointCellX, int pointCellZ, float x, float z) {
        double seatedX = x;
        double seatedZ = z;
        int column = copyX(cellX, cellZ, pointCellX, x);
        int row = cellZ;
        int zLaps = zLaps(cellZ);
        if (zLaps != 0) {
            seatedX -= zLaps * this.skew;
            seatedZ -= zLaps * this.zLap;
            row -= zLaps * this.zCells;
        }

        if (this.xCells != RtfLap.NO_PERIOD) {
            int laps = Math.floorDiv(column, this.xCells);
            seatedX -= laps * this.xLap;
            column -= laps * this.xCells;
        }

        return new Seat(column, row, (float) seatedX, (float) seatedZ);
    }

    public float interpolate(float x, float z, Corner corner) {
        float cellZ = z / this.zSpacing;
        int row = (int) Math.floor(cellZ);
        return lerp(row(x, row, corner), row(x, row + 1, corner), cellZ - row);
    }

    private float row(float x, int row, Corner corner) {
        int laps = zLaps(row);
        float cellX = (float) ((x - laps * this.skew) / this.xSpacing);
        int column = (int) Math.floor(cellX);
        int canonicalRow = row - laps * this.zCells;
        return lerp(corner.at(foldX(column), canonicalRow), corner.at(foldX(column + 1), canonicalRow),
                cellX - column);
    }

    private int foldX(int column) {
        return this.xCells == RtfLap.NO_PERIOD ? column : Math.floorMod(column, this.xCells);
    }

    private int zLaps(int cellZ) {
        return this.zCells == RtfLap.NO_PERIOD ? 0 : Math.floorDiv(cellZ, this.zCells);
    }

    private static float lerp(float from, float to, float t) {
        return from + t * (to - from);
    }

    private double onSeatStep(float coordinate) {
        double step = Math.ulp((float) (SEAT_REACH * (this.xLap + this.zLap + Math.abs(this.skew))));
        return Math.rint(coordinate / step) * step;
    }

    private static int lapCell(double coordinate, int cells, double lap) {
        return (int) Math.floor(coordinate * cells / lap);
    }

    private static float snapped(double lap, int cells, float spacing) {
        return cells == RtfLap.NO_PERIOD ? spacing : (float) (lap / cells);
    }
}
