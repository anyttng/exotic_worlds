package com.exoticworlds.shape.cuboid.stretch;

import org.joml.Vector2d;
import org.joml.Vector2dc;

public record CornerStretch(double farWeight, double turn) {
    static final double NEAR_BLOCKS = 4.0;
    static final double FAR_BLOCKS = 16.0;
    private static final double QUARTER_TURN = Math.PI / 2.0;
    private static final double NEAR_WIDENING = 1.0 / 3.0;

    public static final CornerStretch ORIGINAL = new CornerStretch(1.0, 0.0);

    static double farWeightAt(double distance) {
        double share = Math.clamp((distance - NEAR_BLOCKS) / (FAR_BLOCKS - NEAR_BLOCKS), 0.0, 1.0);
        return share * share * (3.0 - 2.0 * share);
    }

    public static double angleBetween(Vector2dc from, Vector2dc to) {
        return Math.atan2(from.x() * to.y() - from.y() * to.x(), from.dot(to));
    }

    double rotationAt(double angle) {
        double near = angle * NEAR_WIDENING;
        double far = Math.copySign(Math.max(Math.abs(angle) - QUARTER_TURN, 0.0), angle);
        return near + (far - near) * this.farWeight + this.turn;
    }

    public Vector2d drawnOffset(Vector2dc towardPlayer, Vector2dc fromVertex) {
        double rotation = rotationAt(angleBetween(towardPlayer, fromVertex));
        double cos = Math.cos(rotation);
        double sin = Math.sin(rotation);
        return new Vector2d(fromVertex.x() * cos - fromVertex.y() * sin, fromVertex.x() * sin + fromVertex.y() * cos);
    }
}
