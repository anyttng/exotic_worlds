package com.exoticworlds.compat.loconautics;

import org.joml.Vector3dc;
import org.jspecify.annotations.Nullable;

import com.exoticworlds.core.JomlVectors;
import com.exoticworlds.core.fold.WorldLoopAttachments;
import com.exoticworlds.engine.fold.NearestCopy;
import com.lycoris.loconautics.trainphysics.SableTrain;
import com.lycoris.loconautics.trainphysics.rail.RailCarriage;

import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class RailAnchors {
    public static void anchorToBody(SableTrain.@Nullable Car car) {
        if (car == null) {
            return;
        }

        anchorToBody(car, car.carriage());
        for (SableTrain.Bogey bogey : car.bogeys()) {
            anchorToBody(car, bogey.rail());
        }
    }

    private static void anchorToBody(SableTrain.Car car, @Nullable RailCarriage rail) {
        if (rail != null) {
            asAnchored(rail).exotic_worlds$anchorToBody(car.subLevelId(), car.carriage());
        }
    }

    public static @Nullable RailCarriage anchorToPoint(@Nullable RailCarriage rail, Vector3dc point) {
        if (rail != null) {
            asAnchored(rail).exotic_worlds$anchorToPoint(JomlVectors.read(point));
        }

        return rail;
    }

    public static Vec3 nearestCopy(@Nullable Level level, Vector3dc anchor, Vec3 point) {
        return NearestCopy.toward(WorldLoopAttachments.getWrappedFoldOfReader(level), JomlVectors.read(anchor), point);
    }

    public static Vector3dc nearestCopy(@Nullable Level level, Vector3dc anchor, Vector3dc point) {
        return NearestCopy.toward(WorldLoopAttachments.getWrappedFoldOfReader(level), anchor, point);
    }

    private static AnchoredRail asAnchored(RailCarriage rail) {
        return (AnchoredRail) (Object) rail;
    }

    private RailAnchors() {
    }
}
