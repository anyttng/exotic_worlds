package com.exoticworlds.compat.map;

import java.util.List;

import org.jspecify.annotations.Nullable;

import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.engine.seam.MapSurfaceCopies.Copies;

import net.minecraft.core.Direction;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

public final class MapCopyBudget {
    public static final int MAX_TILE_BLITS = 16_384;

    public static Copies painted(@Nullable WorldFold fold, List<WorldCopies.Copy> copies) {
        AxisCopies x = fold == null ? AxisCopies.UNBOUNDED : AxisCopies.of(fold, Direction.Axis.X);
        AxisCopies z = fold == null ? AxisCopies.UNBOUNDED : AxisCopies.of(fold, Direction.Axis.Z);
        int minDx = 0;
        int maxDx = 0;
        int minDz = 0;
        int maxDz = 0;
        for (WorldCopies.Copy copy : copies) {
            minDx = Math.min(minDx, copy.dx());
            maxDx = Math.max(maxDx, copy.dx());
            minDz = Math.min(minDz, copy.dz());
            maxDz = Math.max(maxDz, copy.dz());
        }

        return new Copies(reachLaps(fold, copies), new BoundingBox(
                paintedMin(x, minDx), Integer.MIN_VALUE, paintedMin(z, minDz),
                paintedMax(x, maxDx), Integer.MAX_VALUE, paintedMax(z, maxDz)));
    }

    public static int reachLaps(@Nullable WorldFold fold, List<WorldCopies.Copy> copies) {
        AxisCopies x = fold == null ? AxisCopies.UNBOUNDED : AxisCopies.of(fold, Direction.Axis.X);
        AxisCopies z = fold == null ? AxisCopies.UNBOUNDED : AxisCopies.of(fold, Direction.Axis.Z);
        int reachLaps = 0;
        for (WorldCopies.Copy copy : copies) {
            reachLaps = Math.max(reachLaps, Math.max(lapsSpanned(x, copy.dx()), lapsSpanned(z, copy.dz())));
        }

        return reachLaps;
    }

    private static int lapsSpanned(AxisCopies copies, int shift) {
        return copies.isLooped() ? -Math.floorDiv(-Math.abs(shift), copies.getWidth()) : 0;
    }

    private static int paintedMin(AxisCopies copies, int shift) {
        return copies.isLooped() ? copies.getMin() + shift : Integer.MIN_VALUE;
    }

    private static int paintedMax(AxisCopies copies, int shift) {
        return copies.isLooped() ? copies.getMax() + shift - 1 : Integer.MAX_VALUE;
    }

    private MapCopyBudget() {
    }
}
