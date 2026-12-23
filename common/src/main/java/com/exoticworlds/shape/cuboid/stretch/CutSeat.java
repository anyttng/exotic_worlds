package com.exoticworlds.shape.cuboid.stretch;

import org.joml.Vector2d;
import org.joml.Vector2dc;

public final class CutSeat {
    public static Vector2d twinOf(Vector2dc fromVertex, boolean isClockwise) {
        return isClockwise
                ? new Vector2d(-fromVertex.y(), fromVertex.x())
                : new Vector2d(fromVertex.y(), -fromVertex.x());
    }

    public static boolean isTwinDrawn(Vector2dc towardPlayer, Vector2dc fromVertex, Vector2dc twin) {
        double angle = CornerStretch.angleBetween(towardPlayer, fromVertex);
        double twinAngle = CornerStretch.angleBetween(towardPlayer, twin);
        double nearer = Math.abs(twinAngle) - Math.abs(angle);
        return nearer < 0.0 || (nearer == 0.0 && twinAngle < angle);
    }

    private CutSeat() {
    }
}
