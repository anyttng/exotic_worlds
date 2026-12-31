package com.exoticworlds.shape.cuboid.stretch;

import org.joml.Vector2d;
import org.joml.Vector2dc;

public record CornerStretch(double farWeight) {
    static final double NEAR_BLOCKS = 4.0;
    static final double FAR_BLOCKS = 16.0;
    private static final double QUARTER_TURN = Math.PI / 2.0;
    private static final double NEAR_WIDENING = 1.0 / 3.0;

    public static CornerStretch at(double distance) {
        return new CornerStretch(smoothed((distance - NEAR_BLOCKS) / (FAR_BLOCKS - NEAR_BLOCKS)));
    }

    static double smoothed(double value) {
        double share = Math.clamp(value, 0.0, 1.0);
        return share * share * (3.0 - 2.0 * share);
    }

    static Vector2d turned(Vector2dc vector, double angle) {
        double cos = Math.cos(angle);
        double sin = Math.sin(angle);
        return new Vector2d(vector.x() * cos - vector.y() * sin, vector.x() * sin + vector.y() * cos);
    }

    public static double angleBetween(Vector2dc from, Vector2dc to) {
        return Math.atan2(from.x() * to.y() - from.y() * to.x(), from.dot(to));
    }

    boolean isFar() {
        return this.farWeight >= 1.0;
    }

    double widthScale() {
        return 1.0 + NEAR_WIDENING * (1.0 - this.farWeight);
    }

    double rotationAt(double angle) {
        double near = angle * NEAR_WIDENING;
        double far = Math.copySign(Math.max(Math.abs(angle) - QUARTER_TURN, 0.0), angle);
        return near + (far - near) * this.farWeight;
    }

    public Vector2d drawnOffset(Vector2dc towardPlayer, Vector2dc fromVertex) {
        return turned(fromVertex, rotationAt(angleBetween(towardPlayer, fromVertex)));
    }
}
