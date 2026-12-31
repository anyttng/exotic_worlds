package com.exoticworlds.shape.cuboid.stretch;

import org.jspecify.annotations.Nullable;

import com.exoticworlds.shape.cuboid.fold.CuboidFace.BoxVector;

public final class PictureHeading {
    private static final double FULL_TURN = 2.0 * Math.PI;
    private static final double CONE_TURN = 1.5 * Math.PI;
    private static final double SAME_STEP_RADIANS = 1.0e-3;
    private static final double LONGEST_STEP_BLOCKS = 10.0;

    private record Stand(BoxVector vertex, double distance, double coneAngle, double clientAngle,
            CornerStretch stretch) {
        double shownFromRay(double heading) {
            double fromRay = heading - this.clientAngle;
            return Math.atan2(this.stretch.widthScale() * Math.sin(fromRay), Math.cos(fromRay));
        }

        double headingShownAt(double shownFromRay) {
            return this.clientAngle
                    + Math.atan2(Math.sin(shownFromRay), this.stretch.widthScale() * Math.cos(shownFromRay));
        }

        boolean isStepFrom(Stand before) {
            double step = wrapped(this.clientAngle - before.clientAngle);
            double coneStep = this.coneAngle - before.coneAngle;
            double blocks = Math.sqrt(this.distance * this.distance + before.distance * before.distance
                    - 2.0 * this.distance * before.distance * Math.cos(step));
            return this.vertex.equals(before.vertex) && blocks <= LONGEST_STEP_BLOCKS
                    && Math.abs(Math.IEEEremainder(step - coneStep, CONE_TURN)) < SAME_STEP_RADIANS;
        }
    }

    private @Nullable Stand stand;

    public double advance(BoxVector vertex, double distance, double coneAngle, double clientAngle, double heading) {
        Stand before = this.stand;
        Stand now = new Stand(vertex, distance, coneAngle, clientAngle, CornerStretch.at(distance));
        this.stand = now;
        if (before == null || !now.isStepFrom(before)
                || (before.stretch.isFar() && now.stretch.isFar())) {
            return 0.0;
        }

        double step = wrapped(clientAngle - before.clientAngle);
        double shownStep = step * (before.stretch.widthScale() + now.stretch.widthScale()) / 2.0;
        return wrapped(now.headingShownAt(before.shownFromRay(heading) - shownStep) - heading);
    }

    public double shownHeading(double heading) {
        Stand now = this.stand;
        return now == null ? heading
                : heading + wrapped(now.shownFromRay(heading) - (heading - now.clientAngle));
    }

    public void forget() {
        this.stand = null;
    }

    private static double wrapped(double angle) {
        return Math.IEEEremainder(angle, FULL_TURN);
    }
}
