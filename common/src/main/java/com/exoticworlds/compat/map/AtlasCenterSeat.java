package com.exoticworlds.compat.map;

import org.jspecify.annotations.Nullable;

import com.exoticworlds.core.fold.WorldFold;
import com.exoticworlds.engine.fold.NearestCopy;
import com.exoticworlds.engine.seam.MapSeamFold;
import com.exoticworlds.shape.flat.fold.PeriodicFold;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import net.minecraft.world.phys.Vec3;

public final class AtlasCenterSeat {
    public static int toward(Direction.Axis axis, MapItemSavedData data, double x, double z) {
        return toward(MapSeamFold.getWrappedFold(null, data.dimension), axis, data.centerX, data.centerZ, x, z);
    }

    static int toward(@Nullable WorldFold fold, Direction.Axis axis, int centerX, int centerZ, double x, double z) {
        return (int) NearestCopy.toward(fold, axis, new Vec3(x, 0.0, z), new Vec3(centerX, 0.0, centerZ));
    }

    public static int insideWorld(Direction.Axis axis, MapItemSavedData data) {
        return insideWorld(MapSeamFold.getWrappedFold(null, data.dimension), axis, data.centerX, data.centerZ);
    }

    static int insideWorld(@Nullable WorldFold fold, Direction.Axis axis, int centerX, int centerZ) {
        BlockPos center = new BlockPos(centerX, 0, centerZ);
        PeriodicFold periodic = PeriodicFold.of(fold);
        return (periodic == null ? center : periodic.fold(center)).get(axis);
    }

    private AtlasCenterSeat() {
    }
}
