package com.exoticworlds.core.fold.transform;

public final class PackedCells {
    public static long pack(int cellX, int cellZ) {
        return ((long) cellZ << Integer.SIZE) | Integer.toUnsignedLong(cellX);
    }

    public static int getX(long cells) {
        return (int) cells;
    }

    public static int getZ(long cells) {
        return (int) (cells >> Integer.SIZE);
    }

    private PackedCells() {
    }
}
