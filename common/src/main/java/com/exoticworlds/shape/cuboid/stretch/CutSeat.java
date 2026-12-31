package com.exoticworlds.shape.cuboid.stretch;

import org.joml.Vector2d;
import org.joml.Vector2dc;

public enum CutSeat {
    HELD(0),
    CLOCKWISE_TWIN(1),
    COUNTERCLOCKWISE_TWIN(-1);

    private final int quarterTurns;

    CutSeat(int quarterTurns) {
        this.quarterTurns = quarterTurns;
    }

    int quarterTurns() {
        return this.quarterTurns;
    }

    public Vector2d apply(Vector2dc fromVertex) {
        return switch (this) {
            case HELD -> new Vector2d(fromVertex);
            case CLOCKWISE_TWIN -> new Vector2d(-fromVertex.y(), fromVertex.x());
            case COUNTERCLOCKWISE_TWIN -> new Vector2d(fromVertex.y(), -fromVertex.x());
        };
    }

    public static boolean isTwinDrawn(Vector2dc towardPlayer, Vector2dc fromVertex, Vector2dc twin) {
        double angle = CornerStretch.angleBetween(towardPlayer, fromVertex);
        double twinAngle = CornerStretch.angleBetween(towardPlayer, twin);
        double nearer = Math.abs(twinAngle) - Math.abs(angle);
        return nearer < 0.0 || (nearer == 0.0 && twinAngle < angle);
    }
}
