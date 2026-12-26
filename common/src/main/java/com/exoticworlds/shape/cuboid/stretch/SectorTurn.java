package com.exoticworlds.shape.cuboid.stretch;

import org.jspecify.annotations.Nullable;

import com.exoticworlds.core.fold.cuboid.CuboidFace.BoxVector;

public final class SectorTurn {
    private static final double FULL_TURN = 2.0 * Math.PI;
    private static final double NEAR_RATE = 4.0 / 3.0;

    private @Nullable BoxVector vertex;
    private double base;
    private double turn;

    public CornerStretch advance(BoxVector vertex, double distance, double coneAngle, double clientAngle) {
        double farWeight = CornerStretch.farWeightAt(distance);
        double anchored = NEAR_RATE * coneAngle - clientAngle;
        if (farWeight >= 1.0 || !vertex.equals(this.vertex)) {
            this.vertex = vertex;
            this.base = -anchored;
            this.turn = 0.0;
            return new CornerStretch(farWeight, 0.0);
        }

        this.turn += wrapped(anchored + this.base - this.turn);
        if (farWeight <= 0.0) {
            this.turn = wrapped(this.turn);
        }

        return new CornerStretch(farWeight, this.turn * (1.0 - farWeight));
    }

    public void forget() {
        this.vertex = null;
    }

    private static double wrapped(double angle) {
        return Math.IEEEremainder(angle, FULL_TURN);
    }
}
